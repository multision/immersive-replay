package dev.multision.immersivereplay.version;

import dev.multision.immersivereplay.record.PlayerDimensionMarker;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketType;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ClientboundKeepAlivePacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.network.protocol.game.GameProtocols;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

import java.util.HashSet;
import java.util.Set;

/**
 * Minecraft 1.20.5 and newer: packets and custom payloads are described by a type object plus a codec, and a
 * payload only keeps its content if its type is registered.
 */
public final class Net {
    public static final int PLAY = 0;
    public static final int PRE_PLAY = 1;
    public static final int UNKNOWN = -1;

    private static final Set<PacketType<?>> PLAY_TYPES = new HashSet<>();
    static {
        GameProtocols.CLIENTBOUND_TEMPLATE.listPackets((type, id) -> PLAY_TYPES.add(type));
    }

    private Net() {}

    public static int phase(Packet<?> packet) {
        // Everything a replay sends that is not a play packet belongs to login or configuration. Packets that
        // exist in both configuration and play (custom payloads, keep-alive, ...) count as play: a restarted
        // connection always begins with packets that only exist before it.
        return PLAY_TYPES.contains(packet.type()) ? PLAY : PRE_PLAY;
    }

    public static boolean isKeepAlive(Object msg) {
        return msg instanceof ClientboundKeepAlivePacket;
    }

    public static ResourceKey<Level> spawnDimension(Object msg) {
        if (msg instanceof ClientboundLoginPacket login) {
            return login.commonPlayerSpawnInfo().dimension();
        }
        if (msg instanceof ClientboundRespawnPacket respawn) {
            return respawn.commonPlayerSpawnInfo().dimension();
        }
        return null;
    }

    public static ResourceLocation payloadId(Object msg) {
        return msg instanceof ClientboundCustomPayloadPacket packet ? packet.payload().type().id() : null;
    }

    /** @return the content of one of this addon's own payloads; null for every other payload */
    public static FriendlyByteBuf payloadData(Object msg) {
        if (((ClientboundCustomPayloadPacket) msg).payload() instanceof MarkerPayload marker) {
            return new FriendlyByteBuf(Unpooled.wrappedBuffer(marker.bytes()));
        }
        return null;
    }

    public static Packet<?> ownPayload(ResourceLocation channel, FriendlyByteBuf content) {
        if (!channel.equals(PlayerDimensionMarker.CHANNEL)) {
            throw new IllegalArgumentException("No payload type registered for " + channel);
        }
        byte[] bytes = new byte[content.readableBytes()];
        content.getBytes(content.readerIndex(), bytes);
        return new ClientboundCustomPayloadPacket(new MarkerPayload(bytes));
    }

    /** The player dimension marker: its bytes are exactly what older versions put on the same channel. */
    public record MarkerPayload(byte[] bytes) implements CustomPacketPayload {
        public static final Type<MarkerPayload> TYPE = new Type<>(PlayerDimensionMarker.CHANNEL);
        public static final StreamCodec<RegistryFriendlyByteBuf, MarkerPayload> CODEC = StreamCodec.of(
                (buf, payload) -> buf.writeBytes(payload.bytes()),
                buf -> {
                    byte[] bytes = new byte[buf.readableBytes()];
                    buf.readBytes(bytes);
                    return new MarkerPayload(bytes);
                });

        @Override
        public Type<MarkerPayload> type() {
            return TYPE;
        }
    }
}
