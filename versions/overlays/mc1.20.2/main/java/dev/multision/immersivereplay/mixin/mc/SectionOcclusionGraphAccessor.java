package dev.multision.immersivereplay.mixin.mc;

import net.minecraft.client.renderer.SectionOcclusionGraph;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SectionOcclusionGraph.class)
public interface SectionOcclusionGraphAccessor {
    @Accessor("needsFullUpdate")
    void immersiveReplay$setNeedsFullUpdate(boolean value);

    @Accessor("viewArea")
    net.minecraft.client.renderer.ViewArea immersiveReplay$getViewArea();
}
