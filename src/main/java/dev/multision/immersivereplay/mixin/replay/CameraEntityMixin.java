package dev.multision.immersivereplay.mixin.replay;

import com.replaymod.replay.camera.CameraEntity;
import com.replaymod.replaystudio.util.Location;
import dev.multision.immersivereplay.camera.CameraPaths;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replay Mod places the camera at an absolute location after seeks and when jumping to a marker. That is a cut,
 * not a movement; see {@link CameraPaths#cameraCut()}.
 */
@Mixin(value = CameraEntity.class, remap = false)
public abstract class CameraEntityMixin {
    @Inject(method = "setCameraPosRot(Lcom/replaymod/replaystudio/util/Location;)V", at = @At("RETURN"), remap = false)
    private void immersiveReplay$placedAtLocation(Location pos, CallbackInfo ci) {
        CameraPaths.cameraCut();
    }
}
