package dev.multision.immersivereplay.fabric;

import dev.multision.immersivereplay.record.PlayerDimensionMarker;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** Fabric API up to Minecraft 1.20.4: channels are plain ids with raw bytes. Minecraft 1.20.5+ replaces this file. */
final class MarkerChannel {
    private MarkerChannel() {}

    /**
     * The marker is consumed from the replay stream before it reaches the client; registering the channel just
     * keeps vanilla from logging it as an unknown custom payload.
     */
    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(PlayerDimensionMarker.CHANNEL, (client, handler, buf, sender) -> {});
    }
}
