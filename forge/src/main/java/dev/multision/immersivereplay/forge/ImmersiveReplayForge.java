package dev.multision.immersivereplay.forge;

import dev.multision.immersivereplay.ImmersiveReplay;
import dev.multision.immersivereplay.record.PlayerDimensionMarker;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.IExtensionPoint;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.NetworkRegistry;

@Mod(ImmersiveReplay.MOD_ID)
public final class ImmersiveReplayForge {
    public ImmersiveReplayForge() {
        // client-only mod: a server without it, or a client connecting to one, must not be rejected
        ModLoadingContext.get().registerExtensionPoint(IExtensionPoint.DisplayTest.class,
                () -> new IExtensionPoint.DisplayTest(() -> IExtensionPoint.DisplayTest.IGNORESERVERONLY,
                        (remoteVersion, isFromServer) -> true));
        if (FMLEnvironment.dist != Dist.CLIENT) {
            return;
        }
        if (!ImmersiveReplay.init(id -> ModList.get().isLoaded(id))) {
            return;
        }
        // The marker stays in the replayed stream; a channel that only marks it handled keeps vanilla from logging it as unknown.
        // Absent on the other side is accepted, so this changes nothing about which servers can be joined.
        NetworkRegistry.ChannelBuilder.named(PlayerDimensionMarker.CHANNEL)
                .networkProtocolVersion(() -> "1")
                .clientAcceptedVersions(version -> true)
                .serverAcceptedVersions(version -> true)
                .eventNetworkChannel()
                .addListener(event -> event.getSource().get().setPacketHandled(true));
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
            if (event.phase == TickEvent.Phase.START) {
                ImmersiveReplay.onStartClientTick();
            } else {
                ImmersiveReplay.onEndClientTick();
            }
        });
    }
}
