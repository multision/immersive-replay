package dev.multision.immersivereplay.mixin.replay;

import com.replaymod.replay.FullReplaySender;
import dev.multision.immersivereplay.playback.ReplayPackets;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Replay Mod 2.6.23: {@code FullReplaySender.channelRead} runs {@code processPacket} and then forwards the packet to
 * the client connection with {@code super.channelRead(ctx, p)}. That forward is the single point every replayed
 * packet passes, in order, in both async (normal playback) and sync (seeking, path playback, export) mode.
 */
@Mixin(value = FullReplaySender.class, remap = false)
public abstract class FullReplaySenderMixin {
    @ModifyArg(
            method = "channelRead",
            at = @At(
                    value = "INVOKE",
                    // no owner on purpose: the super class is ChannelInboundHandlerAdapter in official Replay
                    // Mod and ChannelDuplexHandler in the Forge port (ReForgedPlay)
                    target = "channelRead(Lio/netty/channel/ChannelHandlerContext;Ljava/lang/Object;)V"
            ),
            index = 1
    )
    private Object immersiveReplay$routePacket(Object msg) {
        return ReplayPackets.onReplayPacket(msg);
    }
}
