package dev.multision.immersivereplay.fabric;

import dev.multision.immersivereplay.version.Net;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

/**
 * Minecraft 1.20.5 and newer: a custom payload can only be written into, and read back from, a recording if its
 * type and codec are registered; unregistered payloads lose their content when read.
 */
final class MarkerChannel {
    private MarkerChannel() {}

    static void register() {
        PayloadTypeRegistry.playS2C().register(Net.MarkerPayload.TYPE, Net.MarkerPayload.CODEC);
        // consumed from the replay stream by this addon; the receiver only keeps vanilla from logging it as unknown
        ClientPlayNetworking.registerGlobalReceiver(Net.MarkerPayload.TYPE, (payload, context) -> {});
    }
}
