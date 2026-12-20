package dev.multision.immersivereplay.version;

import dev.multision.immersivereplay.mixin.mc.LevelRendererAccessor;
import net.minecraft.client.renderer.LevelRenderer;

/**
 * Vanilla's incremental terrain bookkeeping that Replay Mod's "force chunk loading" loop waits on. Minecraft 1.18
 * and newer; older versions replace this file.
 */
public final class PortalTerrain {
    private PortalTerrain() {}

    /**
     * Immersive Portals recomputes the visible set from scratch on every pass, so the only consumers of these two
     * have nothing left to do; without clearing them Replay Mod's loop never ends for a world seen through a portal.
     */
    public static void clearVanillaBookkeeping(LevelRenderer renderer) {
        LevelRendererAccessor accessor = (LevelRendererAccessor) renderer;
        accessor.immersiveReplay$setNeedsFullRenderChunkUpdate(false);
        accessor.immersiveReplay$getRecentlyCompiledChunks().clear();
    }

    /** Called during an export before Replay Mod forces the chunks of {@code renderer}; nothing to prepare here. */
    public static void beforeForcedLoading(LevelRenderer renderer) {
    }
}
