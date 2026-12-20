package dev.multision.immersivereplay.mixin.ip;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;
import qouteall.imm_ptl.core.teleportation.ClientTeleportationManager;

@Mixin(value = ClientTeleportationManager.class, remap = false)
public interface ClientTeleportationManagerAccessor {
    /** Null makes Immersive Portals skip its next "did the player move through a portal" check. */
    @Accessor(value = "lastPlayerEyePos", remap = false)
    static void immersiveReplay$setLastPlayerEyePos(Vec3 pos) {
        throw new AssertionError();
    }

    /** Public in some Immersive Portals versions, private in others (2.x). */
    @Invoker(value = "forceTeleportPlayer", remap = false)
    static void immersiveReplay$forceTeleportPlayer(ResourceKey<Level> dimension, Vec3 pos) {
        throw new AssertionError();
    }
}
