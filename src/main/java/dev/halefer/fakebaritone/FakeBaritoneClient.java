package dev.halefer.fakebaritone;

import baritone.api.BaritoneAPI;
import baritone.api.pathing.goals.GoalXZ;
import baritone.api.pathing.goals.GoalNear;
import com.github.exopandora.shouldersurfing.api.client.ShoulderSurfing;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;

public final class FakeBaritoneClient implements ClientModInitializer {
    private static boolean shoulderModeActive;
    private static boolean wasDriving;
    private static int ticksSincePlan;
    private static BlockPos lastGoal;
    private static Entity lastFollowedEntity;
    private static double lastDirectionX;
    private static double lastDirectionZ;
    // Snapshot the camera basis when manual steering starts. Baritone rotates the player
    // while pathing; reading the live camera yaw every tick would feed that rotation back
    // into the requested direction and turn lateral input into a diagonal goal.
    private static double steeringYaw;
    private static Boolean originalAllowSprint;
    private static Boolean originalAllowParkour;
    private static Boolean originalFreeLook;
    private static Boolean originalBlockFreeLook;

    private static final double GOAL_DISTANCE = 28.0;
    private static final double GOAL_REFRESH_DISTANCE = 8.0;
    private static final double DIRECTION_DOT_THRESHOLD = 0.996; // about 5 degrees

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(FakeBaritoneClient::tick);
    }

    private static void tick(MinecraftClient client) {
        // Shoulder Surfing's own perspective state is the sole on/off switch.
        boolean inShoulderPerspective;
        try {
            inShoulderPerspective = ShoulderSurfing.getInstance().isShoulderSurfing();
        } catch (Throwable unavailable) {
            inShoulderPerspective = false;
        }

        if (inShoulderPerspective != shoulderModeActive) {
            shoulderModeActive = inShoulderPerspective;
            if (!shoulderModeActive) {
                releaseControl();
            }
            if (client.player != null) {
                client.player.sendMessage(
                        Text.literal("Shoulder Surfing + Baritone: " + (shoulderModeActive ? "ON" : "OFF")),
                        true
                );
            }
        }

        if (!shoulderModeActive) return;
        if (client.player == null || client.world == null) {
            if (wasDriving) releaseControl();
            return;
        }

        ClientPlayerEntity player = client.player;
        boolean forward = client.options.forwardKey.isPressed();
        boolean back = client.options.backKey.isPressed();
        boolean left = client.options.leftKey.isPressed();
        boolean right = client.options.rightKey.isPressed();

        // Resolve all eight WASD directions in the live Shoulder Surfing camera basis.
        double forwardInput = (forward ? 1.0 : 0.0) - (back ? 1.0 : 0.0);
        double strafeInput = (right ? 1.0 : 0.0) - (left ? 1.0 : 0.0);
        if (forwardInput == 0.0 && strafeInput == 0.0) {
            if (wasDriving) releaseControl();
            return;
        }

        if (!wasDriving) {
            steeringYaw = ShoulderSurfing.getInstance().getCamera().getYRot();
        }
        double cameraYaw = Math.toRadians(steeringYaw);
        double sin = Math.sin(cameraYaw);
        double cos = Math.cos(cameraYaw);

        // Minecraft yaw 0 faces +Z. The right vector is perpendicular to camera forward.
        // Shoulder Surfing exposes a mirrored lateral camera basis in this custom BTP setup.
        // Invert only the strafe component so LEFT produces a left-side world-space goal.
        double directionX = (-sin * forwardInput) - (cos * strafeInput);
        double directionZ = ( cos * forwardInput) - (sin * strafeInput);
        double length = Math.hypot(directionX, directionZ);
        if (length < 1.0E-6) return;
        directionX /= length;
        directionZ /= length;

        // A living entity under the crosshair while moving forward expresses follow intent.
        // The target is pursued with Baritone's normal path process, not direct movement.
        Entity followedEntity = null;
        if (forwardInput > 0.0 && client.crosshairTarget instanceof EntityHitResult entityHit) {
            Entity candidate = entityHit.getEntity();
            if (candidate instanceof LivingEntity && candidate != player && candidate.isAlive()
                    && player.squaredDistanceTo(candidate) <= 48.0 * 48.0) {
                followedEntity = candidate;
            }
        }

        var baritone = BaritoneAPI.getProvider().getPrimaryBaritone();
        if (originalAllowSprint == null) {
            originalAllowSprint = BaritoneAPI.getSettings().allowSprint.value;
        }
        if (originalAllowParkour == null) {
            originalAllowParkour = BaritoneAPI.getSettings().allowParkour.value;
        }
        if (originalFreeLook == null) {
            originalFreeLook = BaritoneAPI.getSettings().freeLook.value;
        }
        if (originalBlockFreeLook == null) {
            originalBlockFreeLook = BaritoneAPI.getSettings().blockFreeLook.value;
        }

        // Let Baritone own the player's rotation while following its path. Its native look
        // behavior temporarily aims at blocks/entities for mining, placing and combat, then
        // returns to the path rotation. Disabling both free-look settings allows the camera
        // to follow that player rotation through Shoulder Surfing's camera integration.
        BaritoneAPI.getSettings().freeLook.value = false;
        BaritoneAPI.getSettings().blockFreeLook.value = false;

        // Sprint follows the user's sprint key; parkour remains enabled for obstacle handling.
        BaritoneAPI.getSettings().allowSprint.value = client.options.sprintKey.isPressed();
        BaritoneAPI.getSettings().allowParkour.value = true;

        ticksSincePlan++;
        if (followedEntity != null) {
            BlockPos targetPos = followedEntity.getBlockPos();
            boolean targetChanged = followedEntity != lastFollowedEntity;
            boolean targetMoved = lastGoal == null || !lastGoal.equals(targetPos);
            // Refresh frequently so the goal follows the moving entity while preserving
            // Baritone's standard pathing, obstacle avoidance, mining and parkour.
            if (!wasDriving || targetChanged || targetMoved || ticksSincePlan >= 4) {
                baritone.getCustomGoalProcess().setGoalAndPath(new GoalNear(targetPos, 2));
                lastGoal = targetPos.toImmutable();
                ticksSincePlan = 0;
            }
            lastFollowedEntity = followedEntity;
        } else {
            double dot = wasDriving && lastFollowedEntity == null
                    ? directionX * lastDirectionX + directionZ * lastDirectionZ
                    : -1.0;
            boolean directionChanged = !wasDriving || lastFollowedEntity != null
                    || dot < DIRECTION_DOT_THRESHOLD;

            double goalDx = lastGoal == null ? Double.POSITIVE_INFINITY : player.getX() - lastGoal.getX();
            double goalDz = lastGoal == null ? Double.POSITIVE_INFINITY : player.getZ() - lastGoal.getZ();
            boolean goalNear = lastGoal == null
                    || goalDx * goalDx + goalDz * goalDz <= GOAL_REFRESH_DISTANCE * GOAL_REFRESH_DISTANCE;

            if (!wasDriving || directionChanged || (goalNear && ticksSincePlan >= 8)) {
                int goalX = MathHelper.floor(player.getX() + directionX * GOAL_DISTANCE);
                int goalZ = MathHelper.floor(player.getZ() + directionZ * GOAL_DISTANCE);

                baritone.getCustomGoalProcess().setGoalAndPath(new GoalXZ(goalX, goalZ));
                lastGoal = new BlockPos(goalX, player.getBlockY(), goalZ);
                lastDirectionX = directionX;
                lastDirectionZ = directionZ;
                ticksSincePlan = 0;
            }
            lastFollowedEntity = null;
        }

        wasDriving = true;
    }

    private static void releaseControl() {
        if (wasDriving) {
            try {
                // Release only the custom-goal process owned by this steering layer.
                // Normal Baritone command processes are not cancelled here.
                BaritoneAPI.getProvider().getPrimaryBaritone().getCustomGoalProcess().onLostControl();
            } catch (Throwable ignored) {
                // Baritone may be transitioning between worlds.
            }
        }

        try {
            if (originalAllowSprint != null) {
                BaritoneAPI.getSettings().allowSprint.value = originalAllowSprint;
            }
            if (originalAllowParkour != null) {
                BaritoneAPI.getSettings().allowParkour.value = originalAllowParkour;
            }
            if (originalFreeLook != null) {
                BaritoneAPI.getSettings().freeLook.value = originalFreeLook;
            }
            if (originalBlockFreeLook != null) {
                BaritoneAPI.getSettings().blockFreeLook.value = originalBlockFreeLook;
            }
        } catch (Throwable ignored) {
            // Settings may be unavailable during shutdown.
        }

        wasDriving = false;
        ticksSincePlan = 0;
        lastGoal = null;
        lastFollowedEntity = null;
        lastDirectionX = 0.0;
        lastDirectionZ = 0.0;
        steeringYaw = 0.0;
        originalAllowSprint = null;
        originalAllowParkour = null;
        originalFreeLook = null;
        originalBlockFreeLook = null;
    }
}
