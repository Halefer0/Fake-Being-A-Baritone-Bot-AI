package dev.halefer.fakebaritone.mixin;

import dev.halefer.fakebaritone.FakeBaritoneClient;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Prevent Shoulder Surfing's coupled-camera tick from copying camera rotation onto the player while Baritone drives. */
@Mixin(targets = "com.github.exopandora.shouldersurfing.client.ShoulderSurfing")
public abstract class ShoulderSurfingRotationGuardMixin {
    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/ClientPlayerEntity;setYaw(F)V"), require = 1)
    private void fakebeingabaritone$guardCameraYaw(ClientPlayerEntity player, float yaw) {
        if (FakeBaritoneClient.shouldSuppressShoulderRotation()) {
            FakeBaritoneClient.logRotationGuard("ShoulderSurfing.tick#setYaw");
            return;
        }
        player.setYaw(yaw);
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/ClientPlayerEntity;setPitch(F)V"), require = 1)
    private void fakebeingabaritone$guardCameraPitch(ClientPlayerEntity player, float pitch) {
        if (FakeBaritoneClient.shouldSuppressShoulderRotation()) {
            FakeBaritoneClient.logRotationGuard("ShoulderSurfing.tick#setPitch");
            return;
        }
        player.setPitch(pitch);
    }
}
