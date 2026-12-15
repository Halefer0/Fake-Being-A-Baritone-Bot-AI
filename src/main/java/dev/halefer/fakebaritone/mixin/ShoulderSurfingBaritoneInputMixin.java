package dev.halefer.fakebaritone.mixin;

import net.minecraft.client.input.Input;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Shoulder Surfing normally rotates/transforms the active movement vector
 * into camera-relative input. Baritone supplies its own PlayerMovementInput,
 * which is already expressed in the player's movement frame. Transforming it
 * a second time corrupts Baritone's path executor commands.
 */
@Mixin(targets = "com.github.exopandora.shouldersurfing.client.InputHandler")
public abstract class ShoulderSurfingBaritoneInputMixin {
    @Inject(method = "updateMovementInput", at = @At("HEAD"), cancellable = true)
    private void fakebeingabaritone$preserveBaritoneInput(Input input, CallbackInfo ci) {
        if (input != null
                && input.getClass().getName().equals("baritone.utils.PlayerMovementInput")) {
            ci.cancel();
        }
    }
}
