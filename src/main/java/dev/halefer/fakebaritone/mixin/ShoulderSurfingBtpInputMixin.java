package dev.halefer.fakebaritone.mixin;

import com.github.exopandora.shouldersurfing.api.client.ShoulderSurfing;
import net.minecraft.client.input.Input;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "com.github.exopandora.shouldersurfing.client.InputHandler", remap = false)
public abstract class ShoulderSurfingBtpInputMixin {
    @Inject(method = "updateMovementInput", at = @At("TAIL"), remap = false)
    private void fakebeingabaritone$applyCustomBtpInput(Input input, CallbackInfo ci) {
        var shoulderSurfing = ShoulderSurfing.getInstance();
        if (shoulderSurfing.isCameraDecoupled()
                || shoulderSurfing.isLookFollowingCrosshairTarget()) {
            return;
        }

        float magnitude = Math.max(
                Math.abs(input.movementForward),
                Math.abs(input.movementSideways)
        );
        if (magnitude <= 0.0F) return;

        input.movementSideways = 0.0F;
        input.movementForward = magnitude;
        input.pressingForward = true;
        input.pressingBack = false;
        input.pressingLeft = false;
        input.pressingRight = false;
    }
}
