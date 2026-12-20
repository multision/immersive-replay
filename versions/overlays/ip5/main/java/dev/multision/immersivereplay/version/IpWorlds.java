package dev.multision.immersivereplay.version;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import qouteall.imm_ptl.core.ClientWorldLoader;

import java.util.Collection;
import java.util.function.Consumer;

/** Immersive Portals' per-dimension world renderers. Immersive Portals 5 and newer. */
public final class IpWorlds {
    private IpWorlds() {}

    public static Collection<LevelRenderer> renderers() {
        return ClientWorldLoader.WORLD_RENDERER_MAP.values();
    }

    /** @return the renderer of an already loaded client world, or null; never creates one */
    public static LevelRenderer renderer(ResourceKey<Level> dimension) {
        return ClientWorldLoader.WORLD_RENDERER_MAP.get(dimension);
    }

    public static void onWorldLoaded(Consumer<ClientLevel> listener) {
        ClientWorldLoader.CLIENT_WORLD_LOAD_EVENT.register(listener);
    }
}
