package dev.multision.immersivereplay.mixin.replay;

import dev.multision.immersivereplay.version.Texts;
import com.replaymod.replay.ReplayHandler;
import com.replaymod.replaystudio.util.Location;
import dev.multision.immersivereplay.ImmersiveReplay;
import dev.multision.immersivereplay.camera.CameraPaths;
import dev.multision.immersivereplay.playback.ReplayPackets;
import dev.multision.immersivereplay.playback.RemoteWorldEntities;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Seeking backwards restarts the replay connection, which recreates the camera in the recording's main dimension.
 * Replay Mod then restores the camera's coordinates only. Restore its dimension too.
 */
@Mixin(value = ReplayHandler.class, remap = false)
public abstract class ReplayHandlerMixin {
    @Shadow private Location targetCameraPosition;

    @Inject(method = "doJump", at = @At("HEAD"))
    private void immersiveReplay$beforeJump(int targetTime, boolean retainCameraPosition, CallbackInfo ci) {
        if (retainCameraPosition) {
            CameraPaths.beforeJump();
        }
    }

    @Inject(method = "moveCameraToTargetPosition", at = @At("RETURN"))
    private void immersiveReplay$restoreDimension(CallbackInfo ci) {
        if (Minecraft.getInstance().isSameThread()) {
            RemoteWorldEntities.finishInterpolationAfterJump();
        }
        Location target = targetCameraPosition;
        if (target == null) {
            return;
        }
        Runnable restore = () -> CameraPaths.afterCameraRestored(target.getX(), target.getY(), target.getZ());
        Minecraft mc = Minecraft.getInstance();
        if (mc.isSameThread()) {
            restore.run();
        } else {
            mc.execute(restore);
        }
    }

    /**
     * Quick Mode plays from world snapshots ReplayStudio reconstructs by parsing vanilla packets. Immersive Portals
     * sends chunks, entities and portals inside its own {@code imm_ptl:rd} payload, which ReplayStudio does not
     * understand, so a Quick Mode view of such a recording has no terrain, no portals and no other dimensions
     * (runtime-confirmed). The addon cannot repair that; tell the user instead of leaving them with a void.
     */
    @Inject(method = "setQuickMode", at = @At("HEAD"))
    private void immersiveReplay$warnAboutQuickMode(boolean quickMode, CallbackInfo ci) {
        if (quickMode && ReplayPackets.STATE.isIpRecording()) {
            ImmersiveReplay.LOGGER.warn("Quick Mode was enabled for a recording made with Immersive Portals. "
                    + "Quick Mode cannot show terrain, portals or other dimensions of such recordings; turn it off.");
            Minecraft.getInstance().gui.setOverlayMessage(Texts.literal(
                    "Quick Mode does not work with Immersive Portals recordings - turn it off (terrain and portals are missing)"),
                    false);
        }
    }
}
