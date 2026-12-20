package dev.multision.immersivereplay.mixin.ip;

import dev.multision.immersivereplay.playback.ReplayState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import qouteall.imm_ptl.core.teleportation.TeleportationUtil;

/**
 * Immersive Portals 3.3.9 detects a portal crossing with {@code lastLocalPos.z > 0 && currentLocalPos.z < 0}.
 * A camera that is exactly on the portal plane in one frame ({@code z == 0}) therefore never crosses: not in
 * that frame (0 is not &lt; 0) and not in the next one (0 is not &gt; 0). That practically never happens to a
 * player, but a keyframed camera path with round numbers hits it easily and the camera then flies through the
 * portal surface without changing worlds (runtime-confirmed during export).
 * <p>
 * In a replay, a previous position exactly on the plane counts as "still in front", so the crossing is detected
 * one frame later, when the camera has actually moved behind the plane. (Moving the current position instead
 * would make the camera bounce straight back through the destination's two-sided portal.)
 */
@Mixin(value = TeleportationUtil.class, remap = false)
public abstract class TeleportationUtilMixin {
    @ModifyVariable(method = "checkTeleportationByPortalLocalPos", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private static Vec3 immersiveReplay$onPlaneIsStillInFront(Vec3 lastLocalPos) {
        if (lastLocalPos.z == 0.0 && ReplayState.inReplay()) {
            return new Vec3(lastLocalPos.x, lastLocalPos.y, 1.0e-7);
        }
        return lastLocalPos;
    }
}
