package dev.multision.immersivereplay.mixin.replay;

import com.replaymod.pathing.properties.CameraProperties;
import dev.multision.immersivereplay.camera.CameraPaths;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Runs right after Replay Mod placed the camera at an interpolated path position.
 *
 * <p>Two descriptors: official Replay Mod relocates Apache's Triple into its own package, the Forge port
 * (ReForgedPlay) does not. Exactly one of them exists; the generic bridge method must not be hooked as well.
 */
@Mixin(value = CameraProperties.Position.class, remap = false)
public abstract class CameraPositionPropertyMixin {
    @Inject(
            method = {
                    "applyToGame(Lcom/replaymod/lib/org/apache/commons/lang3/tuple/Triple;Ljava/lang/Object;)V",
                    "applyToGame(Lorg/apache/commons/lang3/tuple/Triple;Ljava/lang/Object;)V"
            },
            at = @At("RETURN"), require = 1, allow = 1)
    private void immersiveReplay$afterApply(CallbackInfo ci) {
        CameraPaths.onPathPositionApplied();
    }
}
