package dev.multision.immersivereplay.mixin.ip;

import dev.multision.immersivereplay.camera.CameraPaths;
import dev.multision.immersivereplay.playback.ReplayState;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import qouteall.imm_ptl.core.teleportation.ClientTeleportationManager;

@Mixin(value = ClientTeleportationManager.class, remap = false)
public abstract class ClientTeleportationManagerMixin {
    /**
     * Immersive Portals 3.3.9: the server confirms portal teleports with {@code imm_ptl:dim_confirm}, and the
     * client force-teleports {@code Minecraft.player} if it is in another dimension. In a replay
     * {@code Minecraft.player} is the editor camera, which must never be moved by recorded gameplay.
     */
    @Inject(method = "acceptSynchronizationDataFromServer", at = @At("HEAD"), cancellable = true)
    private static void immersiveReplay$keepCameraWhereItIs(
            ResourceKey<Level> dimension, Vec3 pos, boolean forceAccept, CallbackInfo ci
    ) {
        if (ReplayState.inReplay()) {
            ci.cancel();
        }
    }

    /** The camera flying through a portal: keep camera path space continuous. */
    @Inject(method = "teleportPlayer", at = @At("HEAD"))
    private static void immersiveReplay$beforeTeleport(CallbackInfo ci) {
        if (ReplayState.inReplay()) {
            CameraPaths.beforePortalTeleport();
        }
    }

    @Inject(method = "teleportPlayer", at = @At("RETURN"))
    private static void immersiveReplay$afterTeleport(CallbackInfo ci) {
        if (ReplayState.inReplay()) {
            CameraPaths.afterPortalTeleport();
        }
    }
}
