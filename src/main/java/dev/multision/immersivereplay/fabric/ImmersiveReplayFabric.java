package dev.multision.immersivereplay.fabric;

import dev.multision.immersivereplay.ImmersiveReplay;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;

public final class ImmersiveReplayFabric implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        if (!ImmersiveReplay.init(FabricLoader.getInstance()::isModLoaded)) {
            return;
        }
        MarkerChannel.register();
        ClientTickEvents.START_CLIENT_TICK.register(mc -> ImmersiveReplay.onStartClientTick());
        ClientTickEvents.END_CLIENT_TICK.register(mc -> ImmersiveReplay.onEndClientTick());
    }
}
