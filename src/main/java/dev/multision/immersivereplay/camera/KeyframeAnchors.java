package dev.multision.immersivereplay.camera;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.Reader;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Which {@link CameraFrame} each position keyframe was created in. Stored in the replay archive as
 * {@value #ENTRY}; Replay Mod's own timeline format is left untouched (its reader rejects unknown properties), so
 * replays and timelines stay loadable without the addon.
 *
 * <p>Entries are keyed by the keyframe's stored position rather than its time, so moving a keyframe along the
 * timeline, undo and redo need no bookkeeping.
 */
public final class KeyframeAnchors {
    public static final String ENTRY = "immersive_replay/camera_anchors.json";
    public static final int VERSION = 1;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static final class FileFormat {
        int version = VERSION;
        Map<String, Entry> anchors = new LinkedHashMap<>();
    }

    /**
     * One anchor as it is in the file: the fields of {@link CameraFrame}. A plain class and not the record
     * itself, because the Gson that older Minecraft versions bundle (2.8.x) cannot read records.
     */
    private static final class Entry {
        String dimension;
        double offX;
        double offY;
        double offZ;
    }

    private final Map<String, CameraFrame> anchors = new LinkedHashMap<>();

    public static String key(double x, double y, double z) {
        return Double.toString(x) + "," + Double.toString(y) + "," + Double.toString(z);
    }

    public void put(double x, double y, double z, CameraFrame frame) {
        anchors.put(key(x, y, z), frame);
    }

    public CameraFrame get(double x, double y, double z) {
        return anchors.get(key(x, y, z));
    }

    public int size() {
        return anchors.size();
    }

    public String toJson() {
        FileFormat f = new FileFormat();
        anchors.forEach((key, frame) -> {
            Entry e = new Entry();
            e.dimension = frame.dimension();
            e.offX = frame.offX();
            e.offY = frame.offY();
            e.offZ = frame.offZ();
            f.anchors.put(key, e);
        });
        return GSON.toJson(f);
    }

    /** @throws IllegalArgumentException if the data was written by a newer, incompatible version */
    public static KeyframeAnchors fromJson(Reader reader) {
        FileFormat f = GSON.fromJson(reader, FileFormat.class);
        KeyframeAnchors result = new KeyframeAnchors();
        if (f == null) {
            return result;
        }
        if (f.version != VERSION) {
            throw new IllegalArgumentException("unsupported " + ENTRY + " version " + f.version);
        }
        if (f.anchors != null) {
            f.anchors.forEach((key, e) ->
                    result.anchors.put(key, new CameraFrame(e.dimension, e.offX, e.offY, e.offZ)));
        }
        return result;
    }
}
