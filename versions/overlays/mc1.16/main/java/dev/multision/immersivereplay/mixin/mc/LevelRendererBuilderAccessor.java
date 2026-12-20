package dev.multision.immersivereplay.mixin.mc;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Minecraft 1.16.5 has no getter for the world renderer's chunk builder. */
@Mixin(LevelRenderer.class)
public interface LevelRendererBuilderAccessor {
    @Accessor("chunkRenderDispatcher")
    ChunkRenderDispatcher immersiveReplay$getChunkBuilder();
}
