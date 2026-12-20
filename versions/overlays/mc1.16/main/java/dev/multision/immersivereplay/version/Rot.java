package dev.multision.immersivereplay.version;

import net.minecraft.world.entity.Entity;

/** An entity's rotation: plain fields up to Minecraft 1.16.5. */
public final class Rot {
    private Rot() {}

    public static float y(Entity entity) {
        return entity.yRot;
    }

    public static float x(Entity entity) {
        return entity.xRot;
    }

    public static void set(Entity entity, float y, float x) {
        entity.yRot = y;
        entity.xRot = x;
    }
}
