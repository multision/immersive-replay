package dev.multision.immersivereplay.util;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import qouteall.imm_ptl.core.ClientWorldLoader;

/** Lookups in Immersive Portals' set of client worlds that exist in every supported version of it. */
public final class Worlds {
    private Worlds() {}

    /** @return the already loaded client world of that dimension, or null; never creates one */
    public static ClientLevel loaded(ResourceKey<Level> dimension) {
        if (!ClientWorldLoader.getIsInitialized()) {
            return null;
        }
        for (ClientLevel world : ClientWorldLoader.getClientWorlds()) {
            if (world.dimension() == dimension) {
                return world;
            }
        }
        return null;
    }
}
