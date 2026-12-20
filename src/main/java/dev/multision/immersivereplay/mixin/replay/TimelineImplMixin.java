package dev.multision.immersivereplay.mixin.replay;

import com.replaymod.replaystudio.pathing.impl.TimelineImpl;
import com.replaymod.replaystudio.pathing.path.Timeline;
import dev.multision.immersivereplay.camera.CameraPaths;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells {@link CameraPaths} which timeline and timeline time the following property applications belong to. */
@Mixin(value = TimelineImpl.class, remap = false)
public abstract class TimelineImplMixin {
    @Inject(method = "applyToGame(JLjava/lang/Object;)V", at = @At("HEAD"))
    private void immersiveReplay$beforeApply(long time, Object replayHandler, CallbackInfo ci) {
        CameraPaths.onTimelineApply((Timeline) this, time);
    }
}
