package dev.multision.immersivereplay.version;

import dev.multision.immersivereplay.mixin.mc.ChunkRenderDispatcherAccessor;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;

import java.util.Queue;

/**
 * A world renderer's chunk builder ("dispatcher"), whose class was renamed over the versions. Minecraft 1.20.2.
 */
public final class ChunkBuilders {
    private ChunkBuilders() {}

    /** @return the renderer's chunk builder, or null while it has none */
    public static Object of(LevelRenderer renderer) {
        return renderer.getSectionRenderDispatcher();
    }

    /** The class Replay Mod's blocking-rebuild mixin adds its bookkeeping fields to. */
    public static Class<?> type() {
        return SectionRenderDispatcher.class;
    }

    /** The pool of build buffers that are not in use right now. */
    public static Queue<?> freeBuffers(Object builder) {
        return ((ChunkRenderDispatcherAccessor) builder).immersiveReplay$getFreeBuffers();
    }

    public static void uploadAll(Object builder) {
        ((SectionRenderDispatcher) builder).uploadAllPendingUploads();
    }

    public static boolean isQueueEmpty(Object builder) {
        return ((SectionRenderDispatcher) builder).isQueueEmpty();
    }
}
