package dev.multision.immersivereplay.playback;

import dev.multision.immersivereplay.version.Versioned;
import com.replaymod.replay.ReplayHandler;
import com.replaymod.replay.camera.CameraEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.player.Player;
import qouteall.imm_ptl.core.ClientWorldLoader;
import qouteall.imm_ptl.core.teleportation.ClientTeleportationManager;

import java.util.UUID;

/**
 * Replay Mod re-acquires a spectated player by UUID after a respawn, but only inside the camera's own world.
 * When the recorded player walks through a portal they reappear in another client world, so bring the camera
 * along. Runs at the start of the client tick, i.e. before {@code CameraEntity.tick()} looks for the player.
 */
public final class SpectatorFollow {
    private SpectatorFollow() {}

    public static void onStartClientTick(Minecraft mc) {
        ReplayHandler handler = ReplayState.handler();
        if (handler == null || mc.level == null || !(mc.player instanceof CameraEntity)) {
            return;
        }
        UUID spectated = handler.getSpectatedUUID();
        if (spectated == null || !ClientWorldLoader.getIsInitialized()) {
            return;
        }
        if (mc.level.getPlayerByUUID(spectated) != null) {
            return;
        }
        for (ClientLevel world : ClientWorldLoader.getClientWorlds()) {
            if (world == mc.level) {
                continue;
            }
            Player target = world.getPlayerByUUID(spectated);
            if (target != null) {
                // Client-side only: moves the camera entity between client worlds, nothing is sent anywhere.
                Versioned.forceTeleport(world.dimension(), target.position());
                handler.spectateEntity(target);
                return;
            }
        }
    }
}
