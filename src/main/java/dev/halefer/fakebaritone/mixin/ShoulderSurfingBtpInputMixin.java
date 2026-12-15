package dev.halefer.fakebaritone.mixin;

import com.github.exopandora.shouldersurfing.api.client.ShoulderSurfing;
import net.minecraft.client.input.Input;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fabric port of BtpStyleInput from the custom Shoulder Surfing JAR supplied
 * by the user. The Forge binary itself cannot be loaded by Fabric, so its
 * custom input transformation is reproduced against the bundled Fabric build.
 */
@Mixin(targets = "com.github.exopandora.shouldersurfing.client.InputHandler", remap = false)
public abstract class ShoulderSurfingBtpInputMixin {
    @Inject(method = "updateMovementInput", at = @At("TAIL"), remap = false)
    private void fakebeingabaritone$applyCustomBtpInput(Input input, CallbackInfo ci) {
        var shoulderSurfing = ShoulderSurfing.getInstance();

        // Match the supplied BtpStyleInput.apply(input, decoupled, followsTarget):
        // it leaves input untouched if either flag is true.
        if (shoulderSurfing.isCameraDecoupled()
                || shoulderSurfing.isLookFollowingCrosshairTarget()) {
            return;
        }

        float magnitude = Math.max(
                Math.abs(input.movementForward),
                Math.abs(input.movementSideways)
        );
        if (magnitude <= 0.0F) {
            return;
        }

        input.movementSideways = 0.0F;
        input.movementForward = magnitude;
        input.pressingForward = true;
        input.pressingBack = false;
        input.pressingLeft = false;
        input.pressingRight = false;
    }
}
