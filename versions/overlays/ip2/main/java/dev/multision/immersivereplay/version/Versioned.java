package dev.multision.immersivereplay.version;

import dev.multision.immersivereplay.mixin.ip.ClientTeleportationManagerAccessor;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The few calls that are spelled differently between Minecraft / Immersive Portals versions. This is the
 * spelling for Minecraft 1.19.x with Immersive Portals 2.x: Entity.level is a field and the client
 * teleportation manager is an object (IPCGlobal.clientTeleportationManager) with private methods.
 */
public final class Versioned {
    private Versioned() {}

    private static ClientTeleportationManagerAccessor manager() {
        return (ClientTeleportationManagerAccessor) qouteall.imm_ptl.core.IPCGlobal.clientTeleportationManager;
    }

    public static Level level(Entity entity) {
        return entity.level;
    }

    /** Immersive Portals' own "put the client player into that world at that position", no server involved. */
    public static void forceTeleport(ResourceKey<Level> dimension, Vec3 pos) {
        manager().immersiveReplay$forceTeleportPlayer(dimension, pos);
        // Immersive Portals 2.x treats the position as the eye position when the dimension changes, which
        // leaves the player one eye height too low. 3.x sets the feet position afterwards; do the same.
        net.minecraft.client.player.LocalPlayer player = net.minecraft.client.Minecraft.getInstance().player;
        if (player != null) {
            player.setPos(pos.x, pos.y, pos.z);
        }
    }

    /** Makes Immersive Portals skip its next "did the player move through a portal" check. */
    public static void forgetLastEyePosition() {
        manager().immersiveReplay$setLastPlayerEyePos(null);
    }
}
