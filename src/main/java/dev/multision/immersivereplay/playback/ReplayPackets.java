package dev.multision.immersivereplay.playback;

import dev.multision.immersivereplay.version.Ids;
import dev.multision.immersivereplay.util.Dims;
import dev.multision.immersivereplay.ImmersiveReplay;
import dev.multision.immersivereplay.version.Bundles;
import dev.multision.immersivereplay.version.IpNet;
import dev.multision.immersivereplay.version.Net;
import dev.multision.immersivereplay.compat.dreamshift.DreamshiftCompat;
import dev.multision.immersivereplay.record.PlayerDimensionMarker;
import dev.multision.immersivereplay.state.RecordedPlayerDimension;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/**
 * Sits between Replay Mod's replay sender and the client connection. Every packet of the replay passes through
 * {@link #onReplayPacket(Object)} exactly once, in recording order, both for linear playback and while seeking.
 */
public final class ReplayPackets {
    public static final RecordedPlayerDimension STATE = new RecordedPlayerDimension();

    private ReplayPackets() {}

    public static ResourceKey<Level> recordedPlayerDimension() {
        String dim = STATE.redirectTarget();
        return dim == null ? null : Dims.key(dim);
    }

    // The Forge port of Immersive Portals sends its own messages through two Forge "simple channels" instead of
    // one custom payload id per message (only the redirect wrapper imm_ptl:rd is the same on both loaders).
    /** q_misc_util's channel: dimension sync and remote procedure calls. Only an Immersive Portals server uses it. */
    private static final ResourceLocation FORGE_MISC_CHANNEL = Ids.of("iputil", "messages");
    /** imm_ptl_core's channel. The first byte is the message index in registration order. */
    private static final ResourceLocation FORGE_CORE_CHANNEL = Ids.of("imm_ptl_core", "messages");
    /** Dim_Confirm is registered first (IPMessage.register): dimension id, then three doubles. */
    private static final int FORGE_DIM_CONFIRM_INDEX = 0;

    // Immersive Portals' own payload ids (Fabric). Written out because the constants holding them moved between
    // classes over the versions; the ids themselves have been the same since 1.16.
    private static final ResourceLocation DIM_SYNC = Ids.of("imm_ptl", "dim_sync");
    private static final ResourceLocation DIM_CONFIRM = Ids.of("imm_ptl", "dim_confirm");
    /** What Immersive Portals 5 and newer call their dimension sync. */
    private static final ResourceLocation DIM_INT_ID_SYNC = Ids.of("imm_ptl", "dim_int_id_sync");

    private static final boolean DEBUG = ImmersiveReplay.DEBUG;
    private static int debugCount;

    public static Object onReplayPacket(Object msg) {
        Object out = route(msg);
        DreamshiftCompat.onRecordedPlayerDimension(STATE.dimension());
        if (DEBUG) {
            ResourceLocation id = Net.payloadId(msg);
            if (debugCount < 60 || id != null && !IpNet.isRedirect(id)) {
                debugCount++;
                ImmersiveReplay.LOGGER.info("[debug] {} {} -> {} (target {})", msg.getClass().getSimpleName(),
                        id != null ? id : "", out == msg ? "pass" : "redirect", STATE.redirectTarget());
            }
        }
        return out;
    }

    @SuppressWarnings("unchecked")
    private static Object route(Object msg) {
        if (!(msg instanceof Packet<?> packet)) {
            return msg;
        }
        if (Bundles.isDelimiter(msg) || Bundles.isBundle(msg)) {
            // Play packets, although not every version lists them under the play protocol: Forge has no protocol
            // for the delimiter, and an assembled bundle is not a wire packet at all in Minecraft 1.20.5+.
            return msg;
        }
        int phase = Net.phase(packet);
        if (phase == Net.UNKNOWN) {
            ImmersiveReplay.LOGGER.warn("Replayed packet {} belongs to no known protocol; left as it is",
                    msg.getClass().getName());
            return msg;
        }
        if (phase == Net.PRE_PLAY) {
            // Login phase: a (re)started replay connection (replay opened, or restarted to seek backwards).
            // Everything after this is rebuilt from the stream.
            if (DEBUG) debugCount = 0;
            STATE.reset();
            DreamshiftCompat.reset();
            IpNet.onReplayRestart();
            return msg;
        }
        ResourceKey<Level> spawn = Net.spawnDimension(msg);
        if (spawn != null) {
            STATE.onLoginOrRespawn(spawn.location().toString());
            return msg;
        }
        ResourceLocation id = Net.payloadId(msg);
        if (id != null) {
            IpNet.onPayloadSeen(id);
            if (IpNet.isRedirect(id)) {
                IpNet.onRedirectSeen(STATE);
                return msg; // already scoped to a dimension by Immersive Portals
            }
            if (id.equals(DIM_SYNC) || id.equals(DIM_INT_ID_SYNC) || id.equals(FORGE_MISC_CHANNEL)) {
                if (!id.equals(FORGE_MISC_CHANNEL)) {
                    IpNet.onDimSync(msg, Net.payloadData(msg));
                }
                STATE.onDimensionSync();
            } else if (id.equals(PlayerDimensionMarker.CHANNEL)) {
                FriendlyByteBuf content = Net.payloadData(msg);
                ResourceKey<Level> dim = content == null ? null : PlayerDimensionMarker.read(content);
                if (dim == null) {
                    ImmersiveReplay.LOGGER.error("Replay contains a player dimension marker of an unsupported "
                            + "version; it was recorded with a newer Immersive Replay. Recorded player placement "
                            + "may be wrong.");
                } else {
                    STATE.onMarker(dim.location().toString());
                }
            } else if (id.equals(DIM_CONFIRM)) {
                ResourceKey<Level> dim = IpNet.readDimension(Net.payloadData(msg));
                STATE.onLegacyTeleportConfirm(dim.location().toString());
            } else if (id.equals(FORGE_CORE_CHANNEL)) {
                FriendlyByteBuf data = Net.payloadData(msg);
                if (data.isReadable() && data.readUnsignedByte() == FORGE_DIM_CONFIRM_INDEX) {
                    ResourceKey<Level> dim = IpNet.readDimension(data);
                    STATE.onLegacyTeleportConfirm(dim.location().toString());
                }
            }
            DreamshiftCompat.onReplayPayload(id, () -> Net.payloadData(msg));
            // Custom payloads are dispatched by channel and are not bound to the client's current world by vanilla
            // code; mods that need a dimension carry it themselves. Leave them untouched.
            return msg;
        }
        if (Net.isKeepAlive(msg)) {
            return msg;
        }

        ResourceKey<Level> dim = recordedPlayerDimension();
        if (dim == null) {
            return msg;
        }
        // Un-redirected play packet in an Immersive Portals recording: it describes the world the recorded player
        // was in (Replay Mod's own player packets, sounds, explosions, ...). Bind it to that world explicitly,
        // exactly like the IP server does for everything else, so it no longer depends on where the camera is.
        return IpNet.redirect(dim, (Packet<ClientGamePacketListener>) msg);
    }
}
