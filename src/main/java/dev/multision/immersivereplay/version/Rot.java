package dev.multision.immersivereplay.version;

import net.minecraft.world.entity.Entity;

/** An entity's rotation: accessor methods since Minecraft 1.17, plain fields before. */
public final class Rot {
    private Rot() {}

    public static float y(Entity entity) {
        return entity.getYRot();
    }

    public static float x(Entity entity) {
        return entity.getXRot();
    }

    public static void set(Entity entity, float y, float x) {
        entity.setYRot(y);
        entity.setXRot(x);
    }
}
