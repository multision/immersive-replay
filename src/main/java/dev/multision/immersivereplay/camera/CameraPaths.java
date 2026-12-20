package dev.multision.immersivereplay.camera;

import dev.multision.immersivereplay.util.Worlds;
import dev.multision.immersivereplay.util.Dims;
import dev.multision.immersivereplay.version.Versioned;
import com.replaymod.pathing.properties.CameraProperties;
import com.replaymod.replay.ReplayHandler;
import com.replaymod.replay.camera.CameraEntity;
import com.replaymod.replaystudio.pathing.path.Keyframe;
import com.replaymod.replaystudio.pathing.path.Path;
import com.replaymod.replaystudio.pathing.path.Timeline;
import dev.multision.immersivereplay.ImmersiveReplay;
import dev.multision.immersivereplay.mixin.ip.ClientTeleportationManagerAccessor;
import dev.multision.immersivereplay.playback.ReplayPackets;
import dev.multision.immersivereplay.playback.ReplayState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import qouteall.imm_ptl.core.ClientWorldLoader;
import qouteall.imm_ptl.core.teleportation.ClientTeleportationManager;

import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * Keeps the editor camera's {@link CameraFrame} up to date and uses it to make Replay Mod camera paths work
 * across Immersive Portals portals and dimensions. All methods run on the client thread.
 */
public final class CameraPaths {
    private static final Minecraft mc = Minecraft.getInstance();

    private static ReplayHandler owner;
    private static KeyframeAnchors anchors = new KeyframeAnchors();
    /** Frame of the camera right now. {@code null} until a camera exists. */
    private static CameraFrame frame;

    // portal teleport in progress
    private static Vec3 teleportFrom;

    // path playback
    private static Timeline playingTimeline;
    private static long playingTime;
    private static String lastSegmentKey;
    /** Anchor of the keyframe that started the segment played last; null when not in continuous playback. */
    private static CameraFrame lastSegmentAnchor;
    private static long lastPlayingTime = Long.MIN_VALUE;

    // seek
    private static CameraFrame frameBeforeJump;

    private CameraPaths() {}

    private static CameraEntity camera() {
        return mc.player instanceof CameraEntity c ? c : null;
    }

    private static String dimensionOf(CameraEntity cam) {
        return Versioned.level(cam).dimension().location().toString();
    }

    private static ResourceKey<Level> key(String dimension) {
        return Dims.key(dimension);
    }

    /** Makes sure the state belongs to the current replay and the frame matches the camera's dimension. */
    private static CameraEntity sync() {
        ReplayHandler handler = ReplayState.handler();
        if (handler != owner) {
            owner = handler;
            frame = null;
            frameBeforeJump = null;
            lastSegmentKey = null;
            lastSegmentAnchor = null;
            anchors = new KeyframeAnchors();
            if (handler != null) {
                loadAnchors(handler);
            }
        }
        CameraEntity cam = handler == null ? null : camera();
        if (cam == null) {
            return null;
        }
        if (frame == null || !frame.dimension().equals(dimensionOf(cam))) {
            // The camera got into this dimension without going through a portal (replay (re)start, spectating,
            // vanilla respawn): there is nothing to be continuous with, path space is the plain coordinates.
            frame = CameraFrame.identity(dimensionOf(cam));
        }
        return cam;
    }

    public static void onClientTick() {
        sync();
    }

    public static CameraFrame currentFrame() {
        sync();
        return frame;
    }

    // ---- portal crossings of the camera (ClientTeleportationManager.teleportPlayer) ----

    public static void beforePortalTeleport() {
        CameraEntity cam = sync();
        teleportFrom = cam == null ? null : cam.position();
    }

    public static void afterPortalTeleport() {
        CameraEntity cam = camera();
        if (cam == null || teleportFrom == null || frame == null) {
            return;
        }
        Vec3 to = cam.position();
        frame = frame.afterPortal(dimensionOf(cam),
                new double[]{teleportFrom.x, teleportFrom.y, teleportFrom.z}, new double[]{to.x, to.y, to.z});
        teleportFrom = null;
        if (ImmersiveReplay.DEBUG) {
            ImmersiveReplay.LOGGER.info("[debug] camera went through a portal, frame is now {}", frame);
        }
    }

    // ---- keyframe creation (SPTimeline.add/updatePositionKeyframe) ----

    /** @return the offset to add to a real camera coordinate before Replay Mod stores it in a keyframe */
    public static double[] keyframeOffset() {
        sync();
        return frame == null ? new double[3] : new double[]{frame.offX(), frame.offY(), frame.offZ()};
    }

    public static void onKeyframeStored(double x, double y, double z) {
        sync();
        if (frame == null || owner == null) {
            return;
        }
        anchors.put(x, y, z, frame);
        saveAnchors(owner);
    }

    // ---- path playback (TimelineImpl.applyToGame, CameraProperties.Position.applyToGame) ----

    public static void onTimelineApply(Timeline timeline, long time) {
        playingTimeline = timeline;
        playingTime = time;
    }

    /** Called right after Replay Mod set the camera to the interpolated path position. */
    public static void onPathPositionApplied() {
        CameraEntity cam = sync();
        if (cam == null) {
            return;
        }
        onPathPositionApplied(cam.getX(), cam.getY(), cam.getZ());
    }

    static void onPathPositionApplied(double x, double y, double z) {
        CameraEntity cam = sync();
        Timeline timeline = playingTimeline;
        if (cam == null || timeline == null) {
            return;
        }
        double[] segmentStart = segmentStart(timeline, playingTime);
        if (segmentStart == null) {
            return;
        }
        CameraFrame anchor = anchors.get(segmentStart[0], segmentStart[1], segmentStart[2]);
        if (anchor == null) {
            return; // keyframe created without the addon: plain coordinates in the camera's current dimension
        }
        String segmentKey = System.identityHashCode(timeline) + "@"
                + KeyframeAnchors.key(segmentStart[0], segmentStart[1], segmentStart[2]);
        boolean restarted = lastSegmentKey == null || playingTime < lastPlayingTime;
        boolean newSegment = restarted || !segmentKey.equals(lastSegmentKey);
        CameraFrame previousAnchor = restarted ? null : lastSegmentAnchor;
        lastSegmentKey = segmentKey;
        lastPlayingTime = playingTime;
        lastSegmentAnchor = anchor;
        if (newSegment && CameraFrame.needsCut(frame, anchor, previousAnchor)) {
            // Start of the path, or a keyframe that is not reachable from the previous one through portals:
            // hard cut into that keyframe's dimension and frame.
            double[] real = anchor.toReal(x, y, z);
            if (!anchor.dimension().equals(dimensionOf(cam))) {
                ResourceKey<Level> dim = key(anchor.dimension());
                ClientLevel world = Worlds.loaded(dim);
                if (world == null) {
                    ImmersiveReplay.LOGGER.warn("Camera keyframe is in dimension {} which does not exist at this "
                            + "point of the replay; leaving the camera where it is", anchor.dimension());
                    return;
                }
                // client-side only: moves the camera entity between client worlds
                Versioned.forceTeleport(dim, new Vec3(real[0], real[1], real[2]));
            }
            frame = anchor;
            restarted = true; // a cut, see below
        }
        double[] real = frame.toReal(x, y, z);
        cam.setCameraPosition(real[0], real[1], real[2]);
        if (restarted) {
            cameraCut(); // first position of a path: the camera is placed there, it did not fly there
        }
        if (ImmersiveReplay.DEBUG) {
            ImmersiveReplay.LOGGER.info("[debug] path t={} path=({}, {}, {}) frame={} camera={} in {}", playingTime,
                    x, y, z, frame, cam.position(), dimensionOf(cam));
        }
    }

    /**
     * The camera was placed somewhere instead of moving there. Immersive Portals compares the camera's position
     * with the one of the previous frame and teleports it if a portal lies in between, so without this a cut
     * whose straight line happens to pass through a portal sends the camera to that portal's destination.
     */
    public static void cameraCut() {
        if (Minecraft.getInstance().isSameThread()) {
            Versioned.forgetLastEyePosition();
        }
    }

    /**
     * Stored position of the keyframe that starts the segment containing {@code time}. Written with {@code var}
     * on purpose: official Replay Mod relocates the tuple and Optional classes these calls return, the Forge port
     * does not, and this way the same source compiles against both.
     */
    private static double[] segmentStart(Timeline timeline, long time) {
        double[] first = null, best = null;
        for (Path path : timeline.getPaths()) {
            if (!path.isActive()) {
                continue;
            }
            for (Keyframe keyframe : path.getKeyframes()) {
                var pos = keyframe.getValue(CameraProperties.POSITION);
                if (!pos.isPresent()) {
                    continue;
                }
                var triple = pos.get();
                double[] xyz = {triple.getLeft(), triple.getMiddle(), triple.getRight()};
                if (first == null) {
                    first = xyz;
                }
                if (keyframe.getTime() <= time) {
                    best = xyz; // keyframes are ordered by time
                }
            }
        }
        return best != null ? best : first;
    }

    // ---- seeking (ReplayHandler.doJump / moveCameraToTargetPosition) ----

    public static void beforeJump() {
        sync();
        frameBeforeJump = frame;
    }

    /** Replay Mod restored the camera's coordinates after a restart; restore its dimension and frame as well. */
    public static void afterCameraRestored(double x, double y, double z) {
        CameraFrame wanted = frameBeforeJump;
        frameBeforeJump = null;
        CameraEntity cam = camera();
        if (wanted == null || cam == null) {
            return;
        }
        if (!wanted.dimension().equals(dimensionOf(cam))) {
            ResourceKey<Level> dim = key(wanted.dimension());
            if (!ClientWorldLoader.getIsInitialized() && mc.level == null) {
                return;
            }
            ClientLevel world = Worlds.loaded(dim);
            if (world == null) {
                return; // that dimension does not exist at the new replay time
            }
            Versioned.forceTeleport(dim, new Vec3(x, y, z));
        }
        frame = wanted;
        leaveUnloadedWorld(cam);
    }

    /**
     * After a seek the camera can be left in a world that still exists but has nothing loaded at the new time (for
     * example a Dreamshift Dreamspace after the recorded player left it). That view is an empty void with no way
     * out, so the camera is put next to the recorded player instead. Linear playback never does this.
     */
    private static void leaveUnloadedWorld(CameraEntity cam) {
        if (mc.level == null || mc.level.getChunkSource().getLoadedChunksCount() > 0
                || !ClientWorldLoader.getIsInitialized()) {
            return;
        }
        String playerDimension = ReplayPackets.STATE.dimension();
        if (playerDimension == null || playerDimension.equals(dimensionOf(cam))) {
            return;
        }
        ClientLevel world = Worlds.loaded(key(playerDimension));
        if (world == null) {
            return;
        }
        for (var player : world.players()) {
            if (!(player instanceof CameraEntity)) {
                ImmersiveReplay.LOGGER.info("Nothing of {} is loaded at this replay time; moving the camera to the "
                        + "recorded player in {}", dimensionOf(cam), playerDimension);
                Versioned.forceTeleport(world.dimension(), player.position());
                frame = CameraFrame.identity(playerDimension);
                return;
            }
        }
    }

    // ---- persistence ----

    private static void loadAnchors(ReplayHandler handler) {
        try {
            var in = handler.getReplayFile().get(KeyframeAnchors.ENTRY);
            if (in.isPresent()) {
                try (InputStreamReader reader = new InputStreamReader(in.get(), StandardCharsets.UTF_8)) {
                    anchors = KeyframeAnchors.fromJson(reader);
                }
            }
        } catch (Exception e) {
            ImmersiveReplay.LOGGER.error("Could not read {} from the replay; camera keyframes will be treated as "
                    + "plain coordinates", KeyframeAnchors.ENTRY, e);
            anchors = new KeyframeAnchors();
        }
    }

    private static void saveAnchors(ReplayHandler handler) {
        try (OutputStream out = handler.getReplayFile().write(KeyframeAnchors.ENTRY)) {
            out.write(anchors.toJson().getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            ImmersiveReplay.LOGGER.error("Could not write {} to the replay", KeyframeAnchors.ENTRY, e);
        }
    }
}
