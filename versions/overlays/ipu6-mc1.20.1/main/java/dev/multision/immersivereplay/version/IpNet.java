package dev.multision.immersivereplay.version;

import dev.multision.immersivereplay.state.RecordedPlayerDimension;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import io.netty.buffer.Unpooled;
import qouteall.imm_ptl.core.ducks.IECustomPayloadPacket;
import qouteall.imm_ptl.core.network.PacketRedirection;
import qouteall.q_misc_util.dimension.DimIntIdMap;
import qouteall.q_misc_util.dimension.DimensionIntId;

/**
 * The "Immersive Portals Updated" fork's 6.x for Minecraft 1.20.1: Immersive Portals 6 with its own backport of the
 * typed payloads of newer Minecraft. A payload object hangs on the vanilla custom payload packet (through the fork's
 * {@code IECustomPayloadPacket}); the redirect wrapper ({@code i:r}) holds the dimension as an integer from the
 * table the server syncs ({@code imm_ptl:dim_int_id_sync}).
 */
public final class IpNet {
    private static final Logger LOG = LogManager.getLogger("ImmersiveReplay");
    private static boolean warned;

    private IpNet() {}

    private static final ResourceLocation HANDSHAKE = Ids.of("iportal", "config_packet");
    /** Whether the recording's server has announced Immersive Portals yet, at the current place in the stream. */
    private static volatile boolean serverAnnounced;

    /** A replay connection (re)started: forget what the stream said so far. */
    public static void onReplayRestart() {
        serverAnnounced = false;
    }

    /**
     * Called for every custom payload of the replay, in stream order, before the next packet is decoded. The fork
     * decodes several vanilla packets differently once the server has announced itself (they then carry a
     * dimension); see ImmPtlNetworkConfigMixin for why its own flag cannot be used while a replay plays.
     */
    public static void onPayloadSeen(ResourceLocation payloadId) {
        if (payloadId.equals(HANDSHAKE)) {
            serverAnnounced = true;
        }
    }

    public static boolean serverAnnounced() {
        return serverAnnounced;
    }

    public static boolean isRedirect(ResourceLocation payloadId) {
        return payloadId.equals(PacketRedirection.payloadId);
    }

    public static void onRedirectSeen(RecordedPlayerDimension state) {
    }

    /** The recording's dimension table, taken from the sync packet as it passes (replay sender thread). */
    private static volatile DimIntIdMap table;

    /**
     * The table is applied by the fork later, on the main thread, which is too late for the packets that follow the
     * sync packet in the stream; so it is read here.
     */
    public static void onDimSync(Object packet, FriendlyByteBuf content) {
        warned = false;
        net.minecraft.nbt.CompoundTag tag = null;
        if (packet instanceof IECustomPayloadPacket custom
                && custom.ip_getPayload() instanceof qouteall.q_misc_util.MiscNetworking.DimIdSyncPacket sync) {
            tag = sync.dimIntIdTag();
        } else if (content != null && content.isReadable()) {
            tag = content.readNbt();
        }
        if (tag != null) {
            table = DimIntIdMap.fromTag(tag);
        }
    }

    public static Object redirect(ResourceKey<Level> dimension, Packet<ClientGamePacketListener> packet) {
        DimIntIdMap table = IpNet.table != null ? IpNet.table : DimensionIntId.clientRecord;
        Integer id = null;
        if (table != null && table.containsDimId(dimension)) {
            id = table.toIntegerId(dimension);
        }
        if (id == null) {
            if (!warned) {
                warned = true;
                LOG.warn("[ImmersiveReplay] Cannot bind {} to {}: the recording's dimension table {}. The packet "
                                + "is passed on unchanged and applies to the world the camera is in.",
                        packet.getClass().getSimpleName(), dimension.location(),
                        table == null ? "has not been seen yet" : "does not contain that dimension");
            }
            return packet;
        }
        // as PacketRedirection.createRedirectedMessage does it (that one needs a running server for the table)
        ClientboundCustomPayloadPacket wrapper =
                new ClientboundCustomPayloadPacket(PacketRedirection.payloadId, new FriendlyByteBuf(Unpooled.buffer()));
        ((IECustomPayloadPacket) wrapper).ip_setPayload(new PacketRedirection.Payload(id, packet));
        return wrapper;
    }

    public static ResourceKey<Level> readDimension(FriendlyByteBuf buf) {
        throw new UnsupportedOperationException(
                "Immersive Portals 4 and newer have no teleport confirmation packet to read a dimension from");
    }
}
