package dev.multision.immersivereplay.mixin.mc;

import net.minecraft.client.renderer.SectionBufferBuilderPool;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Minecraft 1.20.4 and newer (the file keeps its old name). */
@Mixin(SectionRenderDispatcher.class)
public interface ChunkRenderDispatcherAccessor {
    @Accessor("bufferPool")
    SectionBufferBuilderPool immersiveReplay$getBufferPool();
}
