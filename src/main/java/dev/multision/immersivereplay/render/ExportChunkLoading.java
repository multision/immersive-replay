package dev.multision.immersivereplay.render;

import com.replaymod.render.hooks.ForceChunkLoadingHook;
import com.replaymod.render.hooks.IForceChunkLoading;
import dev.multision.immersivereplay.ImmersiveReplay;
import dev.multision.immersivereplay.version.PortalTerrain;
import net.minecraft.client.multiplayer.ClientLevel;
import dev.multision.immersivereplay.version.ChunkBuilders;
import dev.multision.immersivereplay.version.IpWorlds;
import net.minecraft.client.renderer.LevelRenderer;
import qouteall.imm_ptl.core.ClientWorldLoader;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.WeakHashMap;
import java.util.concurrent.locks.LockSupport;

/**
 * Video export: Replay Mod blocks every frame until all visible chunks are built ("force chunk loading"), but
 * installs that hook only on the one {@code LevelRenderer} that is current when the export starts.
 *
 * <ul>
 * <li>Worlds seen through portals have their own renderer, so their chunks would pop in asynchronously in the
 *     exported frames, and the hook would be lost when a camera path moves into another dimension. We install
 *     the same hook on every Immersive Portals world renderer.</li>
 * <li>While a world is rendered through a portal, Immersive Portals replaces vanilla's terrain setup, so the two
 *     flags Replay Mod's loop waits on are never cleared and the export hangs forever. We clear them after each of
 *     IP's own visibility passes, which makes the loop converge once nothing is left to build.</li>
 * <li>Immersive Portals lets all world renderers share one pool of chunk build buffers
 *     ({@code SharedBlockMeshBuffers}). Replay Mod's blocking wait ({@code Mixin_BlockOnChunkRebuilds}) treats
 *     "all buffers are back" as "this renderer is done", and compares against the pool size it saw when the
 *     renderer was created. A build of <em>another</em> world that is waiting for its upload on the (blocked)
 *     render thread therefore dead-locks the export, and a renderer created while the pool was in use waits for
 *     a count that never comes. Before each world render we finish the outstanding work of every renderer and
 *     correct that count.</li>
 * </ul>
 */
public final class ExportChunkLoading {
    /** Debug switch to reproduce the unpatched behaviour for remote worlds. */
    private static final boolean NO_REMOTE = Boolean.getBoolean("immersive_replay.noRemoteForceLoad");

    private static ForceChunkLoadingHook activeHook;

    private static final long DRAIN_TIMEOUT_NANOS = 30_000_000_000L;
    /** Largest number of free buffers seen per buffer pool, i.e. its size once every build has finished. */
    private static final Map<Queue<?>, Integer> poolSize = new WeakHashMap<>();
    private static Field replayTotalBufferCount;
    private static boolean replayFieldMissing;

    private ExportChunkLoading() {}

    /** Called every client tick: learn the size of the buffer pools while nothing is being built. */
    public static void samplePools() {
        if (!ClientWorldLoader.getIsInitialized()) {
            return;
        }
        for (LevelRenderer renderer : IpWorlds.renderers()) {
            Object dispatcher = ChunkBuilders.of(renderer);
            if (dispatcher != null) {
                samplePool(dispatcher);
            }
        }
    }

    private static int samplePool(Object dispatcher) {
        Queue<?> pool = ChunkBuilders.freeBuffers(dispatcher);
        int free = pool.size();
        return poolSize.merge(pool, free, Math::max);
    }

    /**
     * Called on the render thread before any world (the camera's or one seen through a portal) is rendered.
     * Brings every chunk builder to rest, so that the blocking wait that follows only ever waits for work it
     * can finish itself.
     */
    public static void beforeWorldRender(LevelRenderer rendering) {
        if (activeHook == null || NO_REMOTE || !ClientWorldLoader.getIsInitialized()) {
            return;
        }
        PortalTerrain.beforeForcedLoading(rendering);
        List<Object> dispatchers = new ArrayList<>();
        for (LevelRenderer renderer : IpWorlds.renderers()) {
            Object dispatcher = ChunkBuilders.of(renderer);
            if (dispatcher != null) {
                dispatchers.add(dispatcher);
            }
        }
        long start = System.nanoTime();
        while (true) {
            boolean idle = true;
            for (Object dispatcher : dispatchers) {
                ChunkBuilders.uploadAll(dispatcher);
                Queue<?> pool = ChunkBuilders.freeBuffers(dispatcher);
                int expected = samplePool(dispatcher);
                if (!ChunkBuilders.isQueueEmpty(dispatcher) || pool.size() < expected) {
                    idle = false;
                }
            }
            if (idle) {
                break;
            }
            if (System.nanoTime() - start > DRAIN_TIMEOUT_NANOS) {
                ImmersiveReplay.LOGGER.error("Chunk builders did not come to rest within 30 s during export; "
                        + "continuing, this frame may miss chunks or the export may stall");
                return;
            }
            LockSupport.parkNanos(100_000L);
        }
        for (Object dispatcher : dispatchers) {
            Queue<?> pool = ChunkBuilders.freeBuffers(dispatcher);
            setReplayTotalBufferCount(dispatcher, pool.size());
        }
    }

    /** {@code totalBufferCount} is a field Replay Mod 2.6.23's Mixin_BlockOnChunkRebuilds adds to the dispatcher. */
    private static void setReplayTotalBufferCount(Object dispatcher, int total) {
        if (replayFieldMissing) {
            return;
        }
        try {
            if (replayTotalBufferCount == null) {
                Field field = ChunkBuilders.type().getDeclaredField("totalBufferCount");
                field.setAccessible(true);
                replayTotalBufferCount = field;
            }
            if (replayTotalBufferCount.getInt(dispatcher) != total) {
                replayTotalBufferCount.setInt(dispatcher, total);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            replayFieldMissing = true;
            ImmersiveReplay.LOGGER.error("Replay Mod's chunk builder bookkeeping is not where it is expected; "
                    + "exports with portals in view may stall", e);
        }
    }

    public static void init() {
        IpWorlds.onWorldLoaded(world -> {
            if (activeHook != null && !NO_REMOTE) {
                install(ClientWorldLoader.getWorldRenderer(world.dimension()), activeHook);
            }
        });
    }

    public static boolean isExporting() {
        return activeHook != null;
    }

    public static void onHookInstalled(ForceChunkLoadingHook hook) {
        activeHook = hook;
        if (NO_REMOTE || !ClientWorldLoader.getIsInitialized()) {
            return;
        }
        int n = 0;
        for (LevelRenderer renderer : IpWorlds.renderers()) {
            install(renderer, hook);
            n++;
        }
        ImmersiveReplay.LOGGER.info("Export started: forcing chunk loading on {} world renderer(s)", n);
    }

    public static void onHookUninstalled(ForceChunkLoadingHook hook) {
        if (activeHook != hook) {
            return;
        }
        activeHook = null;
        if (ClientWorldLoader.getIsInitialized()) {
            for (LevelRenderer renderer : IpWorlds.renderers()) {
                IForceChunkLoading.from(renderer).replayModRender_setHook(null);
            }
        }
    }

    private static void install(LevelRenderer renderer, ForceChunkLoadingHook hook) {
        IForceChunkLoading.from(renderer).replayModRender_setHook(hook);
    }

    /** Called after Immersive Portals computed the visible sections of {@code level} for a portal view. */
    public static void afterPortalVisibilityPass(ClientLevel level) {
        if (activeHook == null) {
            return;
        }
        LevelRenderer renderer = IpWorlds.renderer(level.dimension());
        if (renderer == null) {
            return;
        }
        PortalTerrain.clearVanillaBookkeeping(renderer);
    }
}
