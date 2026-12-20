package dev.multision.immersivereplay.version;

import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ClientboundKeepAlivePacket;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/**
 * How the packets of a replay look in this Minecraft version. This file is for Minecraft up to 1.20.1, where a
 * custom payload is a channel id plus raw bytes; 1.20.2 rewrote that and replaces this file.
 */
public final class Net {
    /** The packet belongs to the play phase. */
    public static final int PLAY = 0;
    /** The packet belongs to what comes before the play phase: a (re)started replay connection. */
    public static final int PRE_PLAY = 1;
    /** The game cannot say which phase the packet belongs to. */
    public static final int UNKNOWN = -1;

    private Net() {}

    public static int phase(Packet<?> packet) {
        ConnectionProtocol protocol = ConnectionProtocol.getProtocolForPacket(packet);
        if (protocol == null) {
            return UNKNOWN;
        }
        return protocol == ConnectionProtocol.PLAY ? PLAY : PRE_PLAY;
    }

    public static boolean isKeepAlive(Object msg) {
        return msg instanceof ClientboundKeepAlivePacket;
    }

    /** @return the dimension a login (join game) or respawn packet puts the player in, null for other packets */
    public static ResourceKey<Level> spawnDimension(Object msg) {
        if (msg instanceof ClientboundLoginPacket login) {
            return Mc.loginDimension(login);
        }
        if (msg instanceof ClientboundRespawnPacket respawn) {
            return respawn.getDimension();
        }
        return null;
    }

    /** @return the channel of a clientbound custom payload packet, null for other packets */
    public static ResourceLocation payloadId(Object msg) {
        return msg instanceof ClientboundCustomPayloadPacket payload ? payload.getIdentifier() : null;
    }

    /**
     * @return an independent view of a custom payload's content (never moves the packet's own reader index), or
     *         null when this version does not keep the raw content of that payload
     */
    public static FriendlyByteBuf payloadData(Object msg) {
        return new FriendlyByteBuf(((ClientboundCustomPayloadPacket) msg).getData().slice());
    }

    /** A clientbound custom payload packet on one of this addon's own channels. */
    public static Packet<?> ownPayload(ResourceLocation channel, FriendlyByteBuf content) {
        return new ClientboundCustomPayloadPacket(channel, content);
    }
}
