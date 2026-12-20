package dev.multision.immersivereplay.playback;

import com.replaymod.replay.ReplayHandler;
import com.replaymod.replay.ReplayModReplay;
import org.jetbrains.annotations.Nullable;

public final class ReplayState {
    private ReplayState() {}

    @Nullable
    public static ReplayHandler handler() {
        ReplayModReplay replay = ReplayModReplay.instance;
        return replay == null ? null : replay.getReplayHandler();
    }

    public static boolean inReplay() {
        return handler() != null;
    }
}
