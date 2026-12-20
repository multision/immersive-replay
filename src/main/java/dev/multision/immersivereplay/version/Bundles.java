package dev.multision.immersivereplay.version;

import net.minecraft.network.protocol.BundleDelimiterPacket;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;

/** Packet bundles exist since Minecraft 1.19.4; older versions replace this file through a build overlay. */
public final class Bundles {
    private Bundles() {}

    public static boolean isDelimiter(Object packet) {
        return packet instanceof BundleDelimiterPacket;
    }

    public static boolean isBundle(Object packet) {
        return packet instanceof ClientboundBundlePacket;
    }
}
