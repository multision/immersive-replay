package dev.multision.immersivereplay.version;

import dev.multision.immersivereplay.mixin.ip.ClientTeleportationManagerAccessor;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The few calls that are spelled differently between Minecraft / Immersive Portals versions. This file is the
 * Minecraft 1.20.1 spelling; other versions replace it through a build overlay (versions/overlays).
 */
public final class Versioned {
    private Versioned() {}

    public static Level level(Entity entity) {
        return entity.level();
    }

    /** Immersive Portals' own "put the client player into that world at that position", no server involved. */
    public static void forceTeleport(ResourceKey<Level> dimension, Vec3 pos) {
        ClientTeleportationManagerAccessor.immersiveReplay$forceTeleportPlayer(dimension, pos);
    }

    /** Makes Immersive Portals skip its next "did the player move through a portal" check. */
    public static void forgetLastEyePosition() {
        ClientTeleportationManagerAccessor.immersiveReplay$setLastPlayerEyePos(null);
    }
}
