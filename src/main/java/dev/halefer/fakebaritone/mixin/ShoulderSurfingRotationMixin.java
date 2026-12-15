package dev.halefer.fakebaritone.mixin;

import dev.halefer.fakebaritone.FakeBaritoneClient;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Shoulder Surfing's normal coupled-camera tick writes camera rotation back
 * onto the player. That fights Baritone's path executor, which owns body yaw
 * and pitch while its PlayerMovementInput is installed.
 */
@Mixin(targets = "com.github.exopandora.shouldersurfing.client.ShoulderSurfing")
public abstract class ShoulderSurfingRotationMixin {
    @Redirect(
            method = "tick",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/network/ClientPlayerEntity;setPitch(F)V"
            )
    )
    private void fakebeingabaritone$keepBaritonePitch(ClientPlayerEntity player, float pitch) {
        if (!FakeBaritoneClient.isBaritoneInputActive()) {
            player.setPitch(pitch);
        }
    }

    @Redirect(
            method = "tick",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/network/ClientPlayerEntity;setYaw(F)V"
            )
    )
    private void fakebeingabaritone$keepBaritoneYaw(ClientPlayerEntity player, float yaw) {
        if (!FakeBaritoneClient.isBaritoneInputActive()) {
            player.setYaw(yaw);
        }
    }

    @Inject(method = "lookAtCrosshairTargetInternal", at = @At("HEAD"), cancellable = true, remap = false)
    private void fakebeingabaritone$keepBaritoneLook(CallbackInfo ci) {
        if (FakeBaritoneClient.isBaritoneInputActive()) {
            ci.cancel();
        }
    }

    @Inject(method = "updatePlayerRotations", at = @At("HEAD"), cancellable = true, remap = false)
    private void fakebeingabaritone$keepBaritoneRotationInterpolation(CallbackInfo ci) {
        if (FakeBaritoneClient.isBaritoneInputActive()) {
            ci.cancel();
        }
    }
}
