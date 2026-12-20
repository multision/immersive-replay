package dev.multision.immersivereplay.version;

import net.minecraft.resources.ResourceLocation;

/** Identifier construction: a constructor up to Minecraft 1.20.6; 1.21 replaces this file. */
public final class Ids {
    private Ids() {}

    public static ResourceLocation of(String namespace, String path) {
        return new ResourceLocation(namespace, path);
    }

    /** "namespace:path", or just "path" for the minecraft namespace. */
    public static ResourceLocation parse(String id) {
        return new ResourceLocation(id);
    }
}
