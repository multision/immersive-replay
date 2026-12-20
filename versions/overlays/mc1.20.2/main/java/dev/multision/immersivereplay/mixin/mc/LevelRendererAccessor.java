package dev.multision.immersivereplay.mixin.mc;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SectionOcclusionGraph;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Minecraft 1.20.2 and newer: the terrain bookkeeping moved into the section occlusion graph. */
@Mixin(LevelRenderer.class)
public interface LevelRendererAccessor {
    @Accessor("sectionOcclusionGraph")
    SectionOcclusionGraph immersiveReplay$getSectionOcclusionGraph();
}
