package dev.multision.immersivereplay.mixin.replay;

import com.replaymod.render.hooks.ForceChunkLoadingHook;
import dev.multision.immersivereplay.render.ExportChunkLoading;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ForceChunkLoadingHook.class, remap = false)
public abstract class ForceChunkLoadingHookMixin {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void immersiveReplay$installed(CallbackInfo ci) {
        ExportChunkLoading.onHookInstalled((ForceChunkLoadingHook) (Object) this);
    }

    @Inject(method = "uninstall", at = @At("RETURN"))
    private void immersiveReplay$uninstalled(CallbackInfo ci) {
        ExportChunkLoading.onHookUninstalled((ForceChunkLoadingHook) (Object) this);
    }
}
