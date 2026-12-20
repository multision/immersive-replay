package dev.multision.immersivereplay.mixin.mc;

import dev.multision.immersivereplay.render.ExportChunkLoading;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererExportMixin {
    /** Runs before Replay Mod's blocking chunk loading, which is injected further down in the same method. */
    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void immersiveReplay$beforeWorldRender(CallbackInfo ci) {
        ExportChunkLoading.beforeWorldRender((LevelRenderer) (Object) this);
    }
}
