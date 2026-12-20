package dev.multision.immersivereplay.version;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** Minecraft 1.20.2 and newer. */
public final class Mc {
    private Mc() {}

    public static ResourceKey<Level> loginDimension(ClientboundLoginPacket login) {
        return login.commonPlayerSpawnInfo().dimension();
    }

    public static Packet<?> removeEntity(int entityId) {
        return new ClientboundRemoveEntitiesPacket(entityId);
    }
}
