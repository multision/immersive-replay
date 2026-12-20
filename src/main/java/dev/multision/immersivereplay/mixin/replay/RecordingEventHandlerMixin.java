package dev.multision.immersivereplay.mixin.replay;

import dev.multision.immersivereplay.version.Mc;
import dev.multision.immersivereplay.version.Versioned;
import com.replaymod.recording.handler.RecordingEventHandler;
import com.replaymod.recording.packet.PacketListener;
import dev.multision.immersivereplay.record.PlayerDimensionMarker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replay Mod records the local player by injecting synthetic packets (spawn, movement, equipment, ...) from
 * {@code RecordingEventHandler}. It only re-spawns that synthetic player on vanilla login/respawn packets, which
 * Immersive Portals never sends for a portal crossing. This records the crossing explicitly, at the client tick it
 * happened: despawn in the old dimension, marker, spawn in the new one.
 */
@Mixin(value = RecordingEventHandler.class, remap = false)
public abstract class RecordingEventHandlerMixin {
    @Shadow @Final private PacketListener packetListener;

    @Shadow public abstract void spawnRecordingPlayer();

    @Unique private ResourceKey<Level> immersiveReplay$lastDimension;

    @Inject(method = "spawnRecordingPlayer", at = @At("HEAD"))
    private void immersiveReplay$markDimension(CallbackInfo ci) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        ResourceKey<Level> dimension = Versioned.level(player).dimension();
        packetListener.save(PlayerDimensionMarker.create(dimension));
        immersiveReplay$lastDimension = dimension;
    }

    @Inject(method = "onPlayerTick", at = @At("HEAD"))
    private void immersiveReplay$detectPortalCrossing(CallbackInfo ci) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || immersiveReplay$lastDimension == null) {
            return;
        }
        if (Versioned.level(player).dimension() != immersiveReplay$lastDimension) {
            // still belongs to the old dimension: the marker is only written by spawnRecordingPlayer below
            packetListener.save(Mc.removeEntity(player.getId()));
            spawnRecordingPlayer();
        }
    }
}
