package dev.multision.immersivereplay.version;

import dev.multision.immersivereplay.mixin.mc.ChunkRenderDispatcherAccessor;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;

import java.util.Queue;

/**
 * A world renderer's chunk builder ("dispatcher"), whose class was renamed over the versions. Minecraft 1.16.5 (no getter on the world renderer).
 */
public final class ChunkBuilders {
    private ChunkBuilders() {}

    /** @return the renderer's chunk builder, or null while it has none */
    public static Object of(LevelRenderer renderer) {
        return ((dev.multision.immersivereplay.mixin.mc.LevelRendererBuilderAccessor) renderer).immersiveReplay$getChunkBuilder();
    }

    /** The class Replay Mod's blocking-rebuild mixin adds its bookkeeping fields to. */
    public static Class<?> type() {
        return ChunkRenderDispatcher.class;
    }

    /** The pool of build buffers that are not in use right now. */
    public static Queue<?> freeBuffers(Object builder) {
        return ((ChunkRenderDispatcherAccessor) builder).immersiveReplay$getFreeBuffers();
    }

    public static void uploadAll(Object builder) {
        ((ChunkRenderDispatcher) builder).uploadAllPendingUploads();
    }

    public static boolean isQueueEmpty(Object builder) {
        return ((ChunkRenderDispatcher) builder).isQueueEmpty();
    }
}
