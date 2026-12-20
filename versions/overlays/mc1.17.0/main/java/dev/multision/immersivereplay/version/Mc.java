package dev.multision.immersivereplay.version;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntityPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** Minecraft 1.17 (the one release where entities are removed one packet each). */
public final class Mc {
    private Mc() {}

    public static ResourceKey<Level> loginDimension(ClientboundLoginPacket login) {
        return login.getDimension();
    }

    /** The packet that removes one entity from the client. */
    public static Packet<?> removeEntity(int entityId) {
        return new ClientboundRemoveEntityPacket(entityId);
    }
}
