package dev.multision.immersivereplay.version;

import dev.multision.immersivereplay.state.RecordedPlayerDimension;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import qouteall.imm_ptl.core.network.PacketRedirection;
import qouteall.q_misc_util.dimension.DimIntIdMap;
import qouteall.q_misc_util.dimension.DimensionIntId;

/**
 * Immersive Portals 5.x (Minecraft 1.20.4). The redirect wrapper is a typed payload ({@code i:r}) holding the
 * dimension as an integer from the table the server syncs ({@code imm_ptl:dim_int_id_sync}); Immersive Portals' own
 * helper for building one needs a running server, so the payload is built here from the client's copy of the
 * table. That copy is filled on the thread the packets arrive on, before the next packet is looked at.
 */
public final class IpNet {
    private static final Logger LOG = LogManager.getLogger("ImmersiveReplay");
    private static boolean warned;

    private IpNet() {}

    /** A replay connection (re)started: forget what the stream said so far. */
    public static void onReplayRestart() {
    }

    /** Called for every custom payload of the replay, in stream order, before the next packet is decoded. */
    public static void onPayloadSeen(ResourceLocation payloadId) {
    }

    public static boolean isRedirect(ResourceLocation payloadId) {
        return payloadId.equals(PacketRedirection.payloadId);
    }

    public static void onRedirectSeen(RecordedPlayerDimension state) {
    }

    /** The recording's dimension table, taken from the sync packet as it passes (replay sender thread). */
    private static volatile DimIntIdMap table;

    /**
     * Immersive Portals 6 only applies the table later, on the main thread, which is too late for the packets
     * that follow it in the stream; so the table is read here. The packet is a raw Fabric payload on Minecraft
     * 1.20.4 (content given) and a typed payload on 1.20.5+ (content null).
     */
    public static void onDimSync(Object packet, FriendlyByteBuf content) {
        warned = false;
        net.minecraft.nbt.CompoundTag tag = null;
        if (content != null) {
            tag = content.readNbt();
        } else if (packet instanceof ClientboundCustomPayloadPacket custom) {
            Object payload = custom.payload();
            if (payload instanceof qouteall.q_misc_util.MiscNetworking.DimIdSyncPacket sync) {
                tag = sync.dimIntIdTag();
            }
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
        return new ClientboundCustomPayloadPacket(new PacketRedirection.Payload(id, packet));
    }

    public static ResourceKey<Level> readDimension(FriendlyByteBuf buf) {
        throw new UnsupportedOperationException(
                "Immersive Portals 4 and newer have no teleport confirmation packet to read a dimension from");
    }
}
