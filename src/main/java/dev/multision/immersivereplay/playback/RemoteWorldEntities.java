package dev.multision.immersivereplay.playback;

import dev.multision.immersivereplay.version.Rot;
import com.replaymod.replay.camera.CameraEntity;
import dev.multision.immersivereplay.mixin.mc.LivingEntityAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import qouteall.imm_ptl.core.ClientWorldLoader;

/**
 * After a jump in time Replay Mod 2.6.23 ({@code ReplayHandler.doJump}) snaps every living entity of
 * {@code mc.world} to its interpolation target, because a paused replay never runs the ticks that would get it
 * there. Entities in the other Immersive Portals client worlds need the same treatment, otherwise they stay
 * part-way along their last movement for as long as the replay is paused.
 */
public final class RemoteWorldEntities {
    private RemoteWorldEntities() {}

    public static void finishInterpolationAfterJump() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !ClientWorldLoader.getIsInitialized()) {
            return;
        }
        for (ClientLevel world : ClientWorldLoader.getClientWorlds()) {
            if (world == mc.level) {
                continue; // done by Replay Mod
            }
            for (Entity entity : world.entitiesForRendering()) {
                if (entity instanceof LivingEntity living && !(entity instanceof CameraEntity)) {
                    LivingEntityAccessor lerp = (LivingEntityAccessor) living;
                    if (lerp.immersiveReplay$getLerpSteps() > 0) {
                        living.setPos(lerp.immersiveReplay$getLerpX(), lerp.immersiveReplay$getLerpY(),
                                lerp.immersiveReplay$getLerpZ());
                        Rot.set(living, (float) lerp.immersiveReplay$getLerpYRot(),
                                (float) lerp.immersiveReplay$getLerpXRot());
                        lerp.immersiveReplay$setLerpSteps(0);
                    }
                }
                entity.xOld = entity.xo = entity.getX();
                entity.yOld = entity.yo = entity.getY();
                entity.zOld = entity.zo = entity.getZ();
                entity.yRotO = Rot.y(entity);
                entity.xRotO = Rot.x(entity);
            }
        }
    }
}
