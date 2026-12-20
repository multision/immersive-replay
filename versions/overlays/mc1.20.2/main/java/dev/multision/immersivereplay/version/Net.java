package dev.multision.immersivereplay.version;

import io.netty.buffer.Unpooled;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ClientboundKeepAlivePacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/**
 * Minecraft 1.20.2 to 1.20.4: custom payloads are typed objects ({@link CustomPacketPayload}) that write
 * themselves, a configuration phase sits between login and play, and several packets are shared by both phases.
 */
public final class Net {
    public static final int PLAY = 0;
    public static final int PRE_PLAY = 1;
    public static final int UNKNOWN = -1;

    private Net() {}

    public static int phase(Packet<?> packet) {
        // Packets that exist in both the configuration and the play phase (custom payloads, keep-alive, ...) count
        // as play: a restarted connection always begins with packets that only exist before it.
        if (ConnectionProtocol.PLAY.codec(PacketFlow.CLIENTBOUND).isValidPacketType(packet)) {
            return PLAY;
        }
        if (ConnectionProtocol.LOGIN.codec(PacketFlow.CLIENTBOUND).isValidPacketType(packet)
                || ConnectionProtocol.CONFIGURATION.codec(PacketFlow.CLIENTBOUND).isValidPacketType(packet)) {
            return PRE_PLAY;
        }
        return UNKNOWN;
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
        return msg instanceof ClientboundCustomPayloadPacket packet ? packet.payload().id() : null;
    }

    /**
     * Fabric API keeps the bytes of payloads it has no type for in a wrapper record that refuses to write itself;
     * its buffer is read through the record's accessor (found by type, so no Fabric-internal class is named
     * here). Any other payload (vanilla's, a mod's, this addon's) is asked to write itself.
     *
     * @return the content, or null if this payload gives no access to it
     */
    public static FriendlyByteBuf payloadData(Object msg) {
        CustomPacketPayload payload = ((ClientboundCustomPayloadPacket) msg).payload();
        java.lang.reflect.Method held = HELD_BUFFER.get(payload.getClass());
        if (held != NONE) {
            try {
                return new FriendlyByteBuf(((io.netty.buffer.ByteBuf) held.invoke(payload)).slice());
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Cannot read the content of payload " + payload.id(), e);
            }
        }
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            payload.write(buf);
        } catch (UnsupportedOperationException notWritable) {
            return null;
        }
        return buf;
    }

    private static final java.lang.reflect.Method NONE;
    static {
        try {
            NONE = Object.class.getMethod("hashCode");
        } catch (NoSuchMethodException e) {
            throw new ExceptionInInitializerError(e);
        }
    }
    /** Per payload class: the accessor of its only buffer-typed record component, or NONE. */
    private static final ClassValue<java.lang.reflect.Method> HELD_BUFFER = new ClassValue<>() {
        @Override
        protected java.lang.reflect.Method computeValue(Class<?> type) {
            if (!type.isRecord() || type == RawPayload.class) {
                return NONE;
            }
            java.lang.reflect.Method found = NONE;
            for (java.lang.reflect.RecordComponent component : type.getRecordComponents()) {
                if (io.netty.buffer.ByteBuf.class.isAssignableFrom(component.getType())) {
                    if (found != NONE) {
                        return NONE;
                    }
                    found = component.getAccessor();
                    found.setAccessible(true);
                }
            }
            return found;
        }
    };

    public static Packet<?> ownPayload(ResourceLocation channel, FriendlyByteBuf content) {
        byte[] bytes = new byte[content.readableBytes()];
        content.getBytes(content.readerIndex(), bytes);
        return new ClientboundCustomPayloadPacket(new RawPayload(channel, bytes));
    }

    /** A payload that is just bytes on a channel, which is all this addon's own entries in a recording are. */
    public record RawPayload(ResourceLocation id, byte[] bytes) implements CustomPacketPayload {
        @Override
        public void write(FriendlyByteBuf buf) {
            buf.writeBytes(bytes);
        }
    }
}
