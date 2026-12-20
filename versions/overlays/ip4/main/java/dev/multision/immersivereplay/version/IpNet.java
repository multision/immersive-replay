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
import qouteall.q_misc_util.dimension.DimensionIdRecord;

/**
 * Immersive Portals 4.x (Minecraft 1.20.2). The redirect wrapper is a typed payload ({@code i:r}) holding the
 * dimension as an integer from the table the server syncs ({@code imm_ptl:dim_sync}); Immersive Portals' own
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

    public static void onDimSync(Object packet, FriendlyByteBuf content) {
        warned = false;
    }

    public static Object redirect(ResourceKey<Level> dimension, Packet<ClientGamePacketListener> packet) {
        DimensionIdRecord table = DimensionIdRecord.clientRecord;
        Integer id = null;
        if (table != null) {
            try {
                id = table.getIntId(dimension);
            } catch (RuntimeException missing) {
                // reported below
            }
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
