package dev.multision.immersivereplay.mixin.mc;

import net.minecraft.client.renderer.SectionBufferBuilderPack;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Queue;

/** Minecraft 1.20.2: the chunk builder is called SectionRenderDispatcher (the file keeps its old name). */
@Mixin(SectionRenderDispatcher.class)
public interface ChunkRenderDispatcherAccessor {
    @Accessor("freeBuffers")
    Queue<SectionBufferBuilderPack> immersiveReplay$getFreeBuffers();
}
