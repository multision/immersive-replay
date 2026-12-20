package dev.multision.immersivereplay.version;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** Small Minecraft spelling differences. Minecraft 1.18 and newer; older versions replace this file. */
public final class Mc {
    private Mc() {}

    public static ResourceKey<Level> loginDimension(ClientboundLoginPacket login) {
        return login.dimension();
    }

    /** The packet that removes one entity from the client. */
    public static Packet<?> removeEntity(int entityId) {
        return new ClientboundRemoveEntitiesPacket(entityId);
    }
}
