package dev.multision.immersivereplay.mixin.mc;

import dev.multision.immersivereplay.ImmersiveReplay;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Per-frame hook; see {@link ImmersiveReplay#onFrameStart()}. */
@Mixin(GameRenderer.class)
public abstract class GameRendererFrameMixin {
    // by name only and without parameters: the signature of render changed in Minecraft 1.21
    @Inject(method = "render", at = @At("HEAD"))
    private void immersiveReplay$frameStart(CallbackInfo ci) {
        ImmersiveReplay.onFrameStart();
    }
}
