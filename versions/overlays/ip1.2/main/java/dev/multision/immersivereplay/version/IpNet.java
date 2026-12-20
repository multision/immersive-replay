package dev.multision.immersivereplay.version;

import io.netty.buffer.Unpooled;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import qouteall.imm_ptl.core.dimension_sync.DimensionIdRecord;

/**
 * Immersive Portals up to 1.2 (Minecraft 1.17 to 1.18.1).
 *
 * <p>These versions put an integer in front of every redirected packet instead of the dimension's name, and the
 * integer comes from a table the server sends once ({@code imm_ptl:dim_sync}). Their own helper for building a
 * redirected packet reads the <em>server's</em> copy of that table, which does not exist while a replay plays, so
 * the wrapper is built here from the table found in the recording itself. The table is taken from the packet as it
 * passes (replay sender thread) rather than from Immersive Portals' client copy, because that copy is only filled
 * later on the main thread.
 */
public final class IpNet {
    private static final Logger LOG = LogManager.getLogger("ImmersiveReplay");
    private static final ResourceLocation REDIRECT = Ids.of("imm_ptl", "rd");

    private static volatile DimensionIdRecord table;
    private static boolean warned;

    private IpNet() {}

    /** A replay connection (re)started: forget what the stream said so far. */
    public static void onReplayRestart() {
    }

    /** Called for every custom payload of the replay, in stream order, before the next packet is decoded. */
    public static void onPayloadSeen(ResourceLocation payloadId) {
    }

    public static boolean isRedirect(ResourceLocation payloadId) {
        return payloadId.equals(REDIRECT);
    }

    /**
     * Called for every redirected packet in the replay. Unused here: these versions announce an Immersive Portals
     * server with a dimension sync packet at the start of the play phase.
     */
    public static void onRedirectSeen(dev.multision.immersivereplay.state.RecordedPlayerDimension state) {
    }

    public static void onDimSync(Object packet, FriendlyByteBuf content) {
        CompoundTag idMap = content.readNbt();
        if (idMap != null) {
            table = DimensionIdRecord.tagToRecord(idMap);
            warned = false;
        }
    }

    private static DimensionIdRecord table() {
        DimensionIdRecord t = table;
        return t != null ? t : DimensionIdRecord.clientRecord;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Object redirect(ResourceKey<Level> dimension, Packet<ClientGamePacketListener> packet) {
        DimensionIdRecord t = table();
        Integer packetId;
        try {
            packetId = ConnectionProtocol.PLAY.getPacketId(PacketFlow.CLIENTBOUND, (Packet) packet);
        } catch (Exception e) {
            throw new IllegalArgumentException(e);
        }
        Integer dimensionId = null;
        if (t != null) {
            try {
                dimensionId = t.getIntId(dimension);
            } catch (RuntimeException missing) {
                // reported below
            }
        }
        if (dimensionId == null || packetId == null) {
            if (!warned) {
                warned = true;
                LOG.warn("[ImmersiveReplay] Cannot bind {} to {}: the recording's dimension table {}. The packet "
                                + "is passed on unchanged and applies to the world the camera is in.",
                        packet.getClass().getSimpleName(), dimension.location(),
                        t == null ? "has not been seen yet" : "does not contain that dimension");
            }
            return packet;
        }
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeInt(dimensionId);
        buf.writeInt(packetId);
        try {
            packet.write(buf); // declares IOException on Minecraft 1.16
        } catch (Exception e) {
            throw new IllegalStateException("Cannot serialize " + packet.getClass().getName(), e);
        }
        return new ClientboundCustomPayloadPacket(REDIRECT, buf);
    }

    public static ResourceKey<Level> readDimension(FriendlyByteBuf buf) {
        int id = buf.readInt();
        DimensionIdRecord t = table();
        if (t == null) {
            throw new IllegalStateException("Immersive Portals dimension id " + id
                    + " cannot be resolved: no dimension table seen in the recording yet");
        }
        return t.getDim(id); // throws with the id in the message when it is not in the table
    }
}
