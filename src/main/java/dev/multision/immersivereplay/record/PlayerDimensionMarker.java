package dev.multision.immersivereplay.record;

import dev.multision.immersivereplay.version.Ids;
import dev.multision.immersivereplay.util.Dims;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import dev.multision.immersivereplay.version.Net;
import net.minecraft.network.protocol.Packet;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * In-stream marker recorded whenever the recording player is (re)spawned or changes dimension through an
 * Immersive Portals portal. It lives in the packet stream (not in a side file) because its position relative to
 * the surrounding packets is what makes seeking deterministic.
 *
 * <p>Wire format: custom payload on channel {@code immersive_replay:player_dim} containing
 * {@code byte version (=1)}, {@code ResourceLocation dimension}. Clients without the addon ignore the channel.
 */
public final class PlayerDimensionMarker {
    public static final ResourceLocation CHANNEL = Ids.of("immersive_replay", "player_dim");
    public static final int VERSION = 1;

    private PlayerDimensionMarker() {}

    public static Packet<?> create(ResourceKey<Level> dimension) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeByte(VERSION);
        buf.writeResourceLocation(dimension.location());
        return Net.ownPayload(CHANNEL, buf);
    }

    /** @return the dimension, or {@code null} if the marker was written by a newer, incompatible format */
    @Nullable
    public static ResourceKey<Level> read(FriendlyByteBuf buf) {
        int version = buf.readByte();
        if (version != VERSION) {
            return null;
        }
        return Dims.key(buf.readResourceLocation());
    }
}
