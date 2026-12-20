package dev.multision.immersivereplay.mixin.replay;

import com.replaymod.simplepathing.SPTimeline;
import dev.multision.immersivereplay.camera.CameraPaths;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Replay Mod 2.6.23 stores the camera's raw coordinates in position keyframes. Store path-space coordinates
 * instead (identical unless the camera has flown through a portal) and remember the frame they were created in.
 */
@Mixin(value = SPTimeline.class, remap = false)
public abstract class SPTimelineMixin {
    @ModifyVariable(method = {"addPositionKeyframe", "updatePositionKeyframe"}, at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private double immersiveReplay$pathX(double x) {
        return x + CameraPaths.keyframeOffset()[0];
    }

    @ModifyVariable(method = {"addPositionKeyframe", "updatePositionKeyframe"}, at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private double immersiveReplay$pathY(double y) {
        return y + CameraPaths.keyframeOffset()[1];
    }

    @ModifyVariable(method = {"addPositionKeyframe", "updatePositionKeyframe"}, at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private double immersiveReplay$pathZ(double z) {
        return z + CameraPaths.keyframeOffset()[2];
    }

    @Inject(method = "addPositionKeyframe", at = @At("RETURN"))
    private void immersiveReplay$added(long time, double x, double y, double z, float yaw, float pitch, float roll,
                                       int spectated, CallbackInfo ci) {
        CameraPaths.onKeyframeStored(x, y, z);
    }

    @Inject(method = "updatePositionKeyframe", at = @At("RETURN"))
    private void immersiveReplay$updated(long time, double x, double y, double z, float yaw, float pitch,
                                         float roll, CallbackInfoReturnable<?> cir) {
        CameraPaths.onKeyframeStored(x, y, z);
    }
}
