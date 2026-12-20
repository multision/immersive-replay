package dev.multision.immersivereplay;

import dev.multision.immersivereplay.camera.CameraPaths;
import dev.multision.immersivereplay.compat.dreamshift.DreamshiftCompat;
import dev.multision.immersivereplay.playback.ReplayState;
import dev.multision.immersivereplay.playback.SpectatorFollow;
import dev.multision.immersivereplay.render.ExportChunkLoading;
import net.minecraft.client.Minecraft;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.function.Predicate;

/**
 * Loader-independent core. The Fabric and Forge entry points call {@link #init} once and forward client ticks.
 */
public final class ImmersiveReplay {
    public static final String MOD_ID = "immersive_replay";
    public static final Logger LOGGER = LogManager.getLogger("ImmersiveReplay");

    /** {@code -Dimmersive_replay.disable=true} turns every hook off, for baseline comparison. */
    public static final boolean DEBUG = Boolean.getBoolean("immersive_replay.debug");
    public static final boolean DISABLED = Boolean.getBoolean("immersive_replay.disable");

    private ImmersiveReplay() {
    }

    /** @return false when the addon is switched off and the caller should register nothing */
    public static boolean init(Predicate<String> isModLoaded) {
        if (DISABLED) {
            LOGGER.warn("Immersive Replay DISABLED by system property (baseline mode)");
            return false;
        }
        ExportChunkLoading.init();
        DreamshiftCompat.init(isModLoaded.test("dreamshift"));
        LOGGER.info("Immersive Replay active");
        return true;
    }

    public static void onStartClientTick() {
        SpectatorFollow.onStartClientTick(Minecraft.getInstance());
        CameraPaths.onClientTick();
    }

    public static void onEndClientTick() {
        ExportChunkLoading.samplePools();
        DreamshiftCompat.onEndClientTick(Minecraft.getInstance());
    }

    /**
     * Start of every rendered frame. A paused replay runs no client ticks, so anything that has to follow the
     * camera while the user flies around or seeks in a paused replay is driven from here as well.
     */
    public static void onFrameStart() {
        if (DISABLED || !ReplayState.inReplay()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        SpectatorFollow.onStartClientTick(mc);
        DreamshiftCompat.onEndClientTick(mc);
    }
}
