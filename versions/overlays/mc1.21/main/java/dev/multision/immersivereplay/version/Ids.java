package dev.multision.immersivereplay.version;

import net.minecraft.resources.ResourceLocation;

/** Identifier construction, Minecraft 1.21 and newer (factory methods). */
public final class Ids {
    private Ids() {}

    public static ResourceLocation of(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
    }

    /** "namespace:path", or just "path" for the minecraft namespace. */
    public static ResourceLocation parse(String id) {
        return ResourceLocation.parse(id);
    }
}
