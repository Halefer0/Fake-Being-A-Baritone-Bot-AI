package dev.halefer.fakebaritone.mixin;

import baritone.api.BaritoneAPI;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Enforces Baritone's native free-look movement mode at the exact point it selects rotation behavior. */
@Mixin(targets = "baritone.behavior.LookBehavior$Target$Mode")
public abstract class BaritoneFreeLookLockMixin {
    @Inject(method = "resolve", at = @At("HEAD"), require = 1)
    private static void fakebeingabaritone$forceFreeLook(baritone.api.utils.IPlayerContext context,
                                                          boolean blockInteract,
                                                          CallbackInfoReturnable<?> cir) {
        BaritoneAPI.getSettings().freeLook.value = true;
    }
}
