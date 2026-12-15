package dev.halefer.fakebaritone.mixin;

import dev.halefer.fakebaritone.FakeBaritoneClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Prevents Shoulder Surfing's decoupled-camera helper from rotating the player during Baritone movement. */
@Mixin(targets = "com.github.exopandora.shouldersurfing.client.ShoulderSurfingCamera")
public abstract class ShoulderSurfingCameraRotationGuardMixin {
    @Inject(method = "turnPlayerWithCamera", at = @At("HEAD"), cancellable = true, require = 1)
    private void fakebeingabaritone$guardPlayerRotation(CallbackInfo ci) {
        if (FakeBaritoneClient.shouldSuppressShoulderRotation()) {
            FakeBaritoneClient.logRotationGuard("ShoulderSurfingCamera.turnPlayerWithCamera");
            ci.cancel();
        }
    }
}
