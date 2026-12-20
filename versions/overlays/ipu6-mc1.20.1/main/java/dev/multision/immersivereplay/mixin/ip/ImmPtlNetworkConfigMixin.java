package dev.multision.immersivereplay.mixin.ip;

import dev.multision.immersivereplay.playback.ReplayState;
import dev.multision.immersivereplay.version.IpNet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import qouteall.imm_ptl.core.network.ImmPtlNetworkConfig;

/**
 * "Immersive Portals Updated" 6.x for Minecraft 1.20.1 reads several vanilla packets differently depending on
 * whether the server has announced Immersive Portals (the player position packet then carries a dimension, for
 * example). It learns that from a handshake packet, but stores it on the main thread and clears it again when the
 * client joins. A live connection gets away with that; a replay decodes the whole stream on its own thread, far
 * ahead of the main thread, so most packets are decoded with the wrong answer and fail ("found 20 bytes extra").
 *
 * <p>While a replay plays, the answer therefore comes from the stream itself: false up to the recorded handshake
 * packet, true after it, kept by the code that sees every replayed packet in order.
 */
@Mixin(value = ImmPtlNetworkConfig.class, remap = false)
public abstract class ImmPtlNetworkConfigMixin {
    @Inject(method = "doesServerHaveImmPtl", at = @At("HEAD"), cancellable = true, remap = false)
    private static void immersiveReplay$fromRecording(CallbackInfoReturnable<Boolean> cir) {
        if (ReplayState.inReplay()) {
            cir.setReturnValue(IpNet.serverAnnounced());
        }
    }
}
