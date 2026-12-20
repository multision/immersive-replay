package dev.multision.immersivereplay.mixin.ip;

import dev.multision.immersivereplay.render.ExportChunkLoading;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import qouteall.imm_ptl.core.render.VisibleSectionDiscovery;

/** Immersive Portals 3.3.9: {@code discoverVisibleSections} is what replaces vanilla {@code setupRender}. */
@Mixin(value = VisibleSectionDiscovery.class, remap = false)
public abstract class VisibleSectionDiscoveryMixin {
    @Inject(method = "discoverVisibleSections", at = @At("RETURN"))
    private static void immersiveReplay$afterDiscovery(CallbackInfo ci) {
        // While IP renders a world (through a portal or not) it is Minecraft's current level.
        ClientLevel level = net.minecraft.client.Minecraft.getInstance().level;
        if (level != null) {
            ExportChunkLoading.afterPortalVisibilityPass(level);
        }
    }
}
