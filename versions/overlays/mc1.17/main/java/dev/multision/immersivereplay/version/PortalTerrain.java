package dev.multision.immersivereplay.version;

import net.minecraft.client.renderer.LevelRenderer;

/**
 * Minecraft 1.17: the renderer has no such bookkeeping, and Immersive Portals for 1.17 has no separate visibility
 * pass to hook; nothing to clear.
 */
public final class PortalTerrain {
    private PortalTerrain() {}

    public static void clearVanillaBookkeeping(LevelRenderer renderer) {
    }

    /** Called during an export before Replay Mod forces the chunks of {@code renderer}; nothing to prepare here. */
    public static void beforeForcedLoading(LevelRenderer renderer) {
    }
}
