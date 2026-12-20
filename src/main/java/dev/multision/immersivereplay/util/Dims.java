package dev.multision.immersivereplay.util;

import dev.multision.immersivereplay.version.Ids;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/** Dimension keys, spelled so that the same source compiles on every supported Minecraft version. */
public final class Dims {
    /** Same key as {@code Registries.DIMENSION} (1.19.3+) / {@code Registry.DIMENSION_REGISTRY} (before). */
    private static final ResourceKey<? extends net.minecraft.core.Registry<Level>> REGISTRY =
            ResourceKey.createRegistryKey(Ids.parse("dimension"));

    private Dims() {}

    public static ResourceKey<Level> key(ResourceLocation id) {
        return ResourceKey.create(REGISTRY, id);
    }

    public static ResourceKey<Level> key(String id) {
        return key(Ids.parse(id));
    }
}
