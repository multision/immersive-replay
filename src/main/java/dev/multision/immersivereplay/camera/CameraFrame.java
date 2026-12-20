package dev.multision.immersivereplay.camera;

/**
 * Relation between "path space" (the coordinates Replay Mod stores in camera keyframes) and the camera's real
 * position: {@code real = path - offset}, inside {@link #dimension}.
 *
 * <p>Replay Mod keyframes are bare x/y/z with no dimension. When the camera flies through an Immersive Portals
 * portal its real coordinates jump (and its dimension may change). By absorbing that jump into the offset, path
 * space stays continuous through the portal, so interpolating between a keyframe before and a keyframe after the
 * portal is a smooth flight through it instead of a straight line between unrelated coordinates.
 *
 * <p>Only the translation of a portal is absorbed. Portals that also rotate or scale keep a continuous position at
 * the crossing point, but the path direction/scale behind them is not transformed.
 *
 * <p>Immutable, no Minecraft dependencies.
 */
public record CameraFrame(String dimension, double offX, double offY, double offZ) {
    public static final double EPSILON = 1e-3;

    public static CameraFrame identity(String dimension) {
        return new CameraFrame(dimension, 0, 0, 0);
    }

    /** The camera was moved from {@code before} to {@code after} (real coordinates) by a portal. */
    public CameraFrame afterPortal(String newDimension, double[] before, double[] after) {
        return new CameraFrame(newDimension,
                offX + before[0] - after[0], offY + before[1] - after[1], offZ + before[2] - after[2]);
    }

    public double[] toPath(double x, double y, double z) {
        return new double[]{x + offX, y + offY, z + offZ};
    }

    public double[] toReal(double x, double y, double z) {
        return new double[]{x - offX, y - offY, z - offZ};
    }

    public boolean sameFrame(CameraFrame other) {
        return other != null && dimension.equals(other.dimension)
                && Math.abs(offX - other.offX) < EPSILON
                && Math.abs(offY - other.offY) < EPSILON
                && Math.abs(offZ - other.offZ) < EPSILON;
    }

    public boolean isIdentity() {
        return Math.abs(offX) < EPSILON && Math.abs(offY) < EPSILON && Math.abs(offZ) < EPSILON;
    }

    /**
     * Decides, at the start of a camera path segment, whether the camera has to be cut into the frame the
     * segment's first keyframe was created in.
     *
     * @param current        the camera's frame now
     * @param anchor         frame of the keyframe starting this segment
     * @param previousAnchor frame of the keyframe that started the segment played just before, or null at the
     *                       start of playback
     */
    public static boolean needsCut(CameraFrame current, CameraFrame anchor, CameraFrame previousAnchor) {
        if (current.sameFrame(anchor)) {
            return false;
        }
        // Both keyframes were placed in the same frame, and the camera has left it since: it went through a
        // portal that lies on the path between them. Keep going in the frame the portal led to.
        return previousAnchor == null || !previousAnchor.sameFrame(anchor);
    }
}
