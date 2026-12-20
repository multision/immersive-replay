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
    /** (Called moveStartPoint in Immersive Portals up to 2.1.) Null makes Immersive Portals skip its next "did the player move through a portal" check. */
    @Accessor(value = "moveStartPoint", remap = false)
    void immersiveReplay$setLastPlayerEyePos(Vec3 pos);

    /** Public in some Immersive Portals versions, private in others (2.x). */
    @Invoker(value = "forceTeleportPlayer", remap = false)
    void immersiveReplay$forceTeleportPlayer(ResourceKey<Level> dimension, Vec3 pos);
}
