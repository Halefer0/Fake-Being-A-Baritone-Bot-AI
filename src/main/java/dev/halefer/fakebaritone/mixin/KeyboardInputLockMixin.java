package dev.halefer.fakebaritone.mixin;

import dev.halefer.fakebaritone.FakeBaritoneClient;
import net.minecraft.client.input.Input;
import net.minecraft.client.input.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
public abstract class KeyboardInputLockMixin {
    @Inject(method = "tick", at = @At("RETURN"))
    private void fakebeingabaritone$blockVanillaMovement(boolean slowDown, float slowDownFactor, CallbackInfo ci) {
        if (!FakeBaritoneClient.shouldLockVanillaMovement()) {
            return;
        }

        Input input = (Input) (Object) this;

        // Only vanilla physical keyboard input is suppressed. Baritone's own
        // PlayerMovementInput is a separate class and remains fully functional.
        input.movementForward = 0.0F;
        input.movementSideways = 0.0F;
        input.pressingForward = false;
        input.pressingBack = false;
        input.pressingLeft = false;
        input.pressingRight = false;
        input.jumping = false;
        input.sneaking = false;
    }
}
