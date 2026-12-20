package dev.multision.immersivereplay.compat.dreamshift;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What the recording client knew about Dreamshift slippage faces at the current point of the replay, rebuilt
 * purely from the recorded {@code dreamshift:slippage_*} payloads.
 * <p>
 * Dreamshift's client cache holds the faces of one dimension, the one the player is in, and drops them when the
 * player changes dimension. In a replay "the player" is the editor camera, so flying the camera into another
 * world and back would leave the wall closed over an open portal (or the reverse) until the recording happens
 * to contain another sync. This class follows the <em>recorded</em> player instead, and
 * {@link #expectedFor(String)} says what the cache has to contain for wherever the camera is.
 * <p>
 * Pure state, no Minecraft or Dreamshift types: faces are opaque objects.
 */
public final class SlippageShadow {
    private String dimension;
    private final Map<UUID, Object> faces = new LinkedHashMap<>();

    public synchronized void reset() {
        dimension = null;
        faces.clear();
    }

    /** The recorded player is now in {@code dim}; like the live client, forget the faces of any other world. */
    public synchronized void onPlayerDimension(String dim) {
        if (dim != null && !dim.equals(dimension)) {
            dimension = dim;
            faces.clear();
        }
    }

    /** {@code dreamshift:slippage_sync}: full snapshot for one dimension. */
    public synchronized void onSync(String dim, Map<UUID, Object> snapshot) {
        dimension = dim;
        faces.clear();
        faces.putAll(snapshot);
    }

    /** {@code dreamshift:slippage_add_or_update}. */
    public synchronized void onAddOrUpdate(String dim, UUID id, Object face) {
        onPlayerDimension(dim);
        faces.put(id, face);
    }

    /** {@code dreamshift:slippage_remove}. */
    public synchronized void onRemove(UUID id) {
        faces.remove(id);
    }

    /** The faces Dreamshift's client cache must hold while the camera is in {@code cameraDimension}. */
    public synchronized List<Object> expectedFor(String cameraDimension) {
        if (cameraDimension == null || !cameraDimension.equals(dimension)) {
            return List.of();
        }
        return new ArrayList<>(faces.values());
    }
}
