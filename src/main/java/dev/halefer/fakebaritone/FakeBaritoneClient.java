package dev.halefer.fakebaritone;

import baritone.api.BaritoneAPI;
import baritone.api.pathing.goals.GoalXZ;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public final class FakeBaritoneClient implements ClientModInitializer {
    private static KeyBinding toggleKey;
    private static boolean enabled;
    private static boolean wasDriving;
    private static int lastSector = Integer.MIN_VALUE;
    private static int ticksSincePlan;
    private static float controlYaw;
    private static BlockPos lastGoal;
    private static Boolean originalAllowSprint;
    private static Boolean originalAllowParkour;

    @Override
    public void onInitializeClient() {
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.fakebeingabaritone.toggle",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_B,
                "key.categories.movement"
        ));
        ClientTickEvents.END_CLIENT_TICK.register(FakeBaritoneClient::tick);
    }

    private static void tick(MinecraftClient client) {
        while (toggleKey.wasPressed()) setEnabled(!enabled, client);
        if (!enabled) return;
        if (client.player == null || client.world == null) {
            if (wasDriving) releaseControl();
            return;
        }

        ClientPlayerEntity player = client.player;
        boolean forward = client.options.forwardKey.isPressed();
        boolean back = client.options.backKey.isPressed();
        boolean left = client.options.leftKey.isPressed();
        boolean right = client.options.rightKey.isPressed();
        int x = (right ? 1 : 0) - (left ? 1 : 0);
        int z = (back ? 1 : 0) - (forward ? 1 : 0);

        if (x == 0 && z == 0) {
            if (wasDriving) releaseControl();
            return;
        }

        int sector = sector(x, z);
        float yaw = player.getYaw();
        if (!wasDriving) controlYaw = yaw;
        boolean directionChanged = sector != lastSector;
        ticksSincePlan++;

        var bot = BaritoneAPI.getProvider().getPrimaryBaritone();
        if (originalAllowSprint == null) originalAllowSprint = BaritoneAPI.getSettings().allowSprint.value;
        if (originalAllowParkour == null) originalAllowParkour = BaritoneAPI.getSettings().allowParkour.value;

        // Sprint permission follows the player's actual sprint key.
        BaritoneAPI.getSettings().allowSprint.value = client.options.sprintKey.isPressed();
        BaritoneAPI.getSettings().allowParkour.value = true;

        double dx = lastGoal == null ? Double.POSITIVE_INFINITY : player.getX() - lastGoal.getX();
        double dz = lastGoal == null ? Double.POSITIVE_INFINITY : player.getZ() - lastGoal.getZ();
        boolean goalNear = lastGoal == null || dx * dx + dz * dz <= 25.0;
        if (!wasDriving || directionChanged || (goalNear && ticksSincePlan >= 8)) {
            // Local WASD direction converted to world yaw; Minecraft yaw 0 faces +Z.
            double relativeAngle = Math.toDegrees(Math.atan2(-x, -z));
            float targetYaw = controlYaw + (float) relativeAngle;
            Vec3d origin = player.getPos();
            double radians = Math.toRadians(targetYaw);
            int goalX = MathHelper.floor(origin.x - Math.sin(radians) * 24.0);
            int goalZ = MathHelper.floor(origin.z + Math.cos(radians) * 24.0);
            BlockPos goal = new BlockPos(goalX, player.getBlockY(), goalZ);

            bot.getCustomGoalProcess().setGoalAndPath(new GoalXZ(goalX, goalZ));
            lastGoal = goal;
            lastSector = sector;
            ticksSincePlan = 0;
        }
        wasDriving = true;
    }

    private static int sector(int x, int z) {
        if (x == 0) return z < 0 ? 0 : 4;
        if (z == 0) return x > 0 ? 2 : 6;
        if (z < 0) return x > 0 ? 1 : 7;
        return x > 0 ? 3 : 5;
    }

    private static void setEnabled(boolean value, MinecraftClient client) {
        enabled = value;
        if (!value) releaseControl();
        if (client.player != null) {
            client.player.sendMessage(Text.literal("Fake Baritone: " + (enabled ? "ON" : "OFF")), true);
        }
    }

    private static void releaseControl() {
        if (wasDriving) {
            try {
                var bot = BaritoneAPI.getProvider().getPrimaryBaritone();
                // Release only our custom-goal process; other Baritone commands remain available.
                bot.getCustomGoalProcess().onLostControl();
                BaritoneAPI.getSettings().allowSprint.value = originalAllowSprint == null || originalAllowSprint;
                BaritoneAPI.getSettings().allowParkour.value = originalAllowParkour != null && originalAllowParkour;
            } catch (Throwable ignored) {
                // Baritone may be unavailable during a world transition.
            }
        }
        wasDriving = false;
        lastSector = Integer.MIN_VALUE;
        lastGoal = null;
        controlYaw = 0.0F;
        ticksSincePlan = 0;
        originalAllowSprint = null;
        originalAllowParkour = null;
    }
}
