package dev.multision.immersivereplay.version;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import qouteall.imm_ptl.core.network.PacketRedirection;
import qouteall.q_misc_util.dimension.DimId;

/**
 * Immersive Portals' packet helpers. This file is for Immersive Portals 1.4 and newer (PacketRedirection,
 * q_misc_util); older versions replace it through a build overlay.
 */
public final class IpNet {
    private IpNet() {}

    /** Is this the payload id of Immersive Portals' "packet for another dimension" wrapper? */
    /** A replay connection (re)started: forget what the stream said so far. */
    public static void onReplayRestart() {
    }

    /** Called for every custom payload of the replay, in stream order, before the next packet is decoded. */
    public static void onPayloadSeen(ResourceLocation payloadId) {
    }

    public static boolean isRedirect(ResourceLocation payloadId) {
        return payloadId.getNamespace().equals("imm_ptl") && payloadId.getPath().equals("rd");
    }

    /** Wraps a play packet the way the Immersive Portals server does, so the client applies it to that world. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Object redirect(ResourceKey<Level> dimension, Packet<ClientGamePacketListener> packet) {
        return PacketRedirection.createRedirectedMessage(dimension, (Packet) packet);
    }

    /** Called with the content of every Immersive Portals dimension sync packet in the replay; unused here. */
    /**
     * Called for every redirected packet in the replay. Unused here: these versions announce an Immersive Portals
     * server with a dimension sync packet at the start of the play phase.
     */
    public static void onRedirectSeen(dev.multision.immersivereplay.state.RecordedPlayerDimension state) {
    }

    public static void onDimSync(Object packet, FriendlyByteBuf content) {
    }

    /** Reads a dimension the way Immersive Portals writes it into its own packets (client side). */
    public static ResourceKey<Level> readDimension(FriendlyByteBuf buf) {
        return DimId.readWorldId(buf, true);
    }
}
