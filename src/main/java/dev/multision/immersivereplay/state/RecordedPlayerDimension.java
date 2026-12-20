package dev.multision.immersivereplay.state;

/**
 * Which dimension the <em>recorded</em> player is in, as a pure function of the packets replayed so far.
 *
 * <p>Immersive Portals moves the player between dimensions without a vanilla respawn packet, and Replay Mod records
 * the local player's own state as plain (un-redirected) packets. During playback those packets must be applied to the
 * world the recorded player was in, which is unrelated to where the editor camera currently is.
 *
 * <p>This class has no Minecraft dependencies so it can be unit tested; dimensions are plain ids
 * ({@code minecraft:the_nether}). It is only ever fed from the replay sender, in packet order, so the result for a
 * given replay timestamp is identical for linear playback and for a seek.
 */
public final class RecordedPlayerDimension {
    private boolean ipRecording;
    private boolean markerSeen;
    private String dimension;

    /** A new connection starts (replay opened, restarted, or seeking backwards). */
    public synchronized void reset() {
        ipRecording = false;
        markerSeen = false;
        dimension = null;
    }

    /** {@code imm_ptl:dim_sync} was replayed: the recording comes from a server running Immersive Portals. */
    public synchronized void onDimensionSync() {
        ipRecording = true;
    }

    /** Vanilla login or respawn packet: authoritative for every kind of recording. */
    public synchronized void onLoginOrRespawn(String dim) {
        dimension = dim;
    }

    /** Our own marker, written at the exact client tick of the dimension change (addon present while recording). */
    public synchronized void onMarker(String dim) {
        markerSeen = true;
        dimension = dim;
    }

    /**
     * {@code imm_ptl:dim_confirm}: the server acknowledging a portal teleport. Only used for recordings made
     * without the addon, because it arrives a few ticks after the client already changed dimension and can arrive
     * out of date when the player crosses back quickly.
     */
    public synchronized void onLegacyTeleportConfirm(String dim) {
        if (!markerSeen) {
            dimension = dim;
        }
    }

    /** @return the dimension the recorded player is in, as far as the stream has told us; may be {@code null} */
    public synchronized String dimension() {
        return dimension;
    }

    public synchronized boolean isIpRecording() {
        return ipRecording;
    }

    public synchronized boolean isAddonRecording() {
        return markerSeen;
    }

    /**
     * @return the dimension un-redirected packets belong to, or {@code null} when packets must be left alone
     *         (recording from a server without Immersive Portals, or nothing known yet)
     */
    public synchronized String redirectTarget() {
        return ipRecording ? dimension : null;
    }
}
