package dev.halefer.fakebaritone;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

public final class FakeBaritoneClient implements ClientModInitializer {
    private static KeyMapping toggleKey;
    private static boolean enabled;
    private static boolean wasDriving;
    private static int lastSector = Integer.MIN_VALUE;
    private static int ticksSincePlan;
    private static float lastYaw;
    private static BlockPos lastGoal;
    private static Boolean originalAllowSprint;
    private static Boolean originalAllowParkour;

    @Override
    public void onInitializeClient() {
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.fakebeingabaritone.toggle",
                GLFW.GLFW_KEY_B,
                "key.categories.movement"
        ));
        ClientTickEvents.END_CLIENT_TICK.register(FakeBaritoneClient::tick);
    }

    private static void tick(Minecraft client) {
        while (toggleKey.consumeClick()) setEnabled(!enabled, client);
        if (!enabled || client.player == null || client.level == null) return;

        LocalPlayer player = client.player;
        boolean forward = client.options.keyUp.isDown();
        boolean back = client.options.keyDown.isDown();
        boolean left = client.options.keyLeft.isDown();
        boolean right = client.options.keyRight.isDown();
        int x = (right ? 1 : 0) - (left ? 1 : 0);
        int z = (back ? 1 : 0) - (forward ? 1 : 0);

        if (x == 0 && z == 0) {
            if (wasDriving) releaseControl();
            return;
        }

        int sector = sector(x, z);
        float yaw = player.getYRot();
        boolean directionChanged = sector != lastSector || Math.abs(Mth.wrapDegrees(yaw - lastYaw)) >= 12.0F;
        ticksSincePlan++;

        var baritone = baritone.api.BaritoneAPI.getProvider().getPrimaryBaritone();
        if (originalAllowSprint == null) originalAllowSprint = baritone.api.BaritoneAPI.getSettings().allowSprint.value;
        if (originalAllowParkour == null) originalAllowParkour = baritone.api.BaritoneAPI.getSettings().allowParkour.value;

        // Respect the player's sprint key instead of Baritone's independent sprint preference.
        baritone.api.BaritoneAPI.getSettings().allowSprint.value = client.options.keySprint.isDown();
        baritone.api.BaritoneAPI.getSettings().allowParkour.value = true;

        boolean goalNear = lastGoal == null || player.blockPosition().distSqr(lastGoal) <= 25.0;
        if (!wasDriving || directionChanged || (goalNear && ticksSincePlan >= 8)) {
            double relativeAngle = Math.toDegrees(Math.atan2(x, -z));
            float targetYaw = yaw + (float) relativeAngle;
            Vec3 origin = player.position();
            double radians = Math.toRadians(targetYaw);
            int goalX = Mth.floor(origin.x - Math.sin(radians) * 24.0);
            int goalZ = Mth.floor(origin.z + Math.cos(radians) * 24.0);
            BlockPos goal = new BlockPos(goalX, player.blockPosition().getY(), goalZ);
            baritone.getCustomGoalProcess().setGoalAndPath(new baritone.api.pathing.goals.GoalXZ(goalX, goalZ));
            lastGoal = goal;
            lastSector = sector;
            lastYaw = yaw;
            ticksSincePlan = 0;
        }
        wasDriving = true;
    }

    private static int sector(int x, int z) {
        // Eight discrete input directions; the camera yaw is applied separately.
        if (x == 0) return z < 0 ? 0 : 4;       // forward / back
        if (z == 0) return x > 0 ? 2 : 6;       // right / left
        if (z < 0) return x > 0 ? 1 : 7;       // forward diagonals
        return x > 0 ? 3 : 5;                  // backward diagonals
    }

    private static void setEnabled(boolean value, Minecraft client) {
        enabled = value;
        if (!value) releaseControl();
        if (client.player != null) {
            client.player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                    "Fake Baritone: " + (enabled ? "ON" : "OFF")), true);
        }
    }

    private static void releaseControl() {
        if (wasDriving) {
            try {
                var baritone = baritone.api.BaritoneAPI.getProvider().getPrimaryBaritone();
                baritone.getCustomGoalProcess().onLostControl();
                baritone.api.BaritoneAPI.getSettings().allowSprint.value = originalAllowSprint == null || originalAllowSprint;
                baritone.api.BaritoneAPI.getSettings().allowParkour.value = originalAllowParkour != null && originalAllowParkour;
            } catch (Throwable ignored) {
                // Baritone may have been unloaded during a world transition.
            }
        }
        wasDriving = false;
        lastSector = Integer.MIN_VALUE;
        lastGoal = null;
        ticksSincePlan = 0;
        originalAllowSprint = null;
        originalAllowParkour = null;
    }
}
