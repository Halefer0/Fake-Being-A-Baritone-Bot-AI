package dev.halefer.fakebaritone;

import baritone.api.BaritoneAPI;
import baritone.api.pathing.goals.GoalNear;
import baritone.api.pathing.goals.GoalXZ;
import com.github.exopandora.shouldersurfing.api.client.ShoulderSurfing;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.text.Text;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.BlockPos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class FakeBaritoneClient implements ClientModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("FakeBeingABaritone");
    private static final double GOAL_DISTANCE = 32.0;
    private static final double GOAL_REFRESH_DISTANCE = 8.0;
    private static final double DIRECTION_DOT_THRESHOLD = 0.996;

    private static boolean shoulderModeActive;
    private static boolean wasDriving;
    private static boolean hasDirectionAnchor;
    private static int ticksSincePlan;
    private static int lastInputMask;
    private static BlockPos lastGoal;
    private static Entity lastFollowedEntity;
    private static double steeringYaw;
    private static double lastDirectionX;
    private static double lastDirectionZ;
    private static double directionAnchorX;
    private static double directionAnchorZ;
    private static Boolean originalAllowSprint;
    private static Boolean originalAllowParkour;
    private static Boolean originalAntiCheatCompatibility;
    private static Boolean originalFreeLook;
    private static boolean rotationGuardLogged;
    private static int diagnosticTicks;

    @Override
    public void onInitializeClient() {
        LOGGER.info("[FBAI][INIT] Integrated controller loaded. Baritone body rotation drives the player; Shoulder Surfing camera follows it while movement is active.");
        ClientTickEvents.END_CLIENT_TICK.register(FakeBaritoneClient::tick);
    }

    public static boolean shouldLockVanillaMovement() {
        try {
            return ShoulderSurfing.getInstance().isShoulderSurfing();
        } catch (Throwable unavailable) {
            LOGGER.error("[FBAI][SHOULDER_CHECK_FAILED] Could not read Shoulder Surfing state.", unavailable);
            return false;
        }
    }


    /**
     * Shoulder Surfing has its own camera-to-player rotation path, independent
     * from Baritone's freeLook setting. Suppress that path while this integration
     * owns movement, including the first input tick before wasDriving is latched.
     */
    public static boolean shouldSuppressShoulderRotation() {
        if (wasDriving) return true;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) return false;
        try {
            if (!ShoulderSurfing.getInstance().isShoulderSurfing()) return false;
        } catch (Throwable unavailable) {
            return false;
        }
        return client.options.forwardKey.isPressed()
                || client.options.backKey.isPressed()
                || client.options.leftKey.isPressed()
                || client.options.rightKey.isPressed();
    }

    public static void logRotationGuard(String source) {
        if (!rotationGuardLogged) {
            rotationGuardLogged = true;
            LOGGER.info("[FBAI][ROTATION_GUARD] Suppressing Shoulder Surfing camera-to-player rotation source={}", source);
        }
    }

    private static void tick(MinecraftClient client) {
        boolean inShoulderPerspective = shouldLockVanillaMovement();

        if (inShoulderPerspective != shoulderModeActive) {
            shoulderModeActive = inShoulderPerspective;
            LOGGER.info("[FBAI][MODE] Shoulder perspective {}", shoulderModeActive ? "ENABLED" : "DISABLED");
            if (!shoulderModeActive) releaseControl("shoulder-perspective-disabled");
            if (client.player != null) {
                client.player.sendMessage(
                        Text.literal("Shoulder Surfing + Baritone: " + (shoulderModeActive ? "ON" : "OFF")),
                        true
                );
            }
        }

        if (!shoulderModeActive) return;
        if (client.player == null || client.world == null) {
            if (wasDriving) releaseControl("player-or-world-unavailable");
            return;
        }

        ClientPlayerEntity player = client.player;
        boolean forward = client.options.forwardKey.isPressed();
        boolean back = client.options.backKey.isPressed();
        boolean left = client.options.leftKey.isPressed();
        boolean right = client.options.rightKey.isPressed();

        double forwardInput = (forward ? 1.0 : 0.0) - (back ? 1.0 : 0.0);
        double strafeInput = (left ? 1.0 : 0.0) - (right ? 1.0 : 0.0);
        if (forwardInput == 0.0 && strafeInput == 0.0) {
            if (wasDriving) releaseControl("movement-keys-released");
            return;
        }

        int inputMask = (forward ? 1 : 0) | (back ? 2 : 0) | (left ? 4 : 0) | (right ? 8 : 0);
        boolean decoupledCamera = ShoulderSurfing.getInstance().isCameraDecoupled();

        // Capture camera yaw as the command's world-space reference. In coupled mode,
        // keep it fixed while Baritone turns the body; otherwise body rotation feeds
        // back into the next goal and bends the requested direction.
        if (!wasDriving || inputMask != lastInputMask || decoupledCamera) {
            steeringYaw = ShoulderSurfing.getInstance().getCamera().getYRot();
            LOGGER.info("[FBAI][STEERING_ANCHOR] keys={} cameraYaw={} bodyYaw={} decoupled={}",
                    inputMask, round(steeringYaw), round(player.getYaw()), decoupledCamera);
        }

        double[] direction = SteeringMath.direction(steeringYaw, forwardInput, strafeInput);
        double directionX = direction[0];
        double directionZ = direction[1];
        if (Math.hypot(directionX, directionZ) < 1.0E-6) {
            LOGGER.warn("[FBAI][INVALID_DIRECTION] keys={} forward={} strafe={} yaw={}",
                    inputMask, forwardInput, strafeInput, steeringYaw);
            return;
        }

        Entity followedEntity = null;
        if (forwardInput > 0.0 && client.crosshairTarget instanceof EntityHitResult entityHit) {
            Entity candidate = entityHit.getEntity();
            if (candidate instanceof LivingEntity && candidate != player && candidate.isAlive()
                    && player.squaredDistanceTo(candidate) <= 48.0 * 48.0) {
                followedEntity = candidate;
            }
        }

        var baritone = BaritoneAPI.getProvider().getPrimaryBaritone();
        if (originalAllowSprint == null) originalAllowSprint = BaritoneAPI.getSettings().allowSprint.value;
        if (originalAllowParkour == null) originalAllowParkour = BaritoneAPI.getSettings().allowParkour.value;
        if (originalAntiCheatCompatibility == null) originalAntiCheatCompatibility = BaritoneAPI.getSettings().antiCheatCompatibility.value;
        if (originalFreeLook == null) originalFreeLook = BaritoneAPI.getSettings().freeLook.value;

        // Let Baritone perform its native body rotation. The camera is synchronized
        // to that resulting rotation below, so movement and view face the same way.
        BaritoneAPI.getSettings().freeLook.value = false;
        // Prevent antiCheatCompatibility from replacing Baritone's local rotation.
        BaritoneAPI.getSettings().antiCheatCompatibility.value = false;
        BaritoneAPI.getSettings().allowSprint.value = client.options.sprintKey.isPressed();
        BaritoneAPI.getSettings().allowParkour.value = true;

        ticksSincePlan++;
        if (followedEntity != null) {
            BlockPos targetPos = followedEntity.getBlockPos();
            boolean targetChanged = followedEntity != lastFollowedEntity;
            boolean targetMoved = lastGoal == null || !lastGoal.equals(targetPos);
            if (!wasDriving || targetChanged || targetMoved || ticksSincePlan >= 4) {
                baritone.getCustomGoalProcess().setGoalAndPath(new GoalNear(targetPos, 2));
                lastGoal = targetPos.toImmutable();
                ticksSincePlan = 0;
                LOGGER.info("[FBAI][GOAL_ENTITY] target={} goal={} playerYaw={} freeLook={} pathing={}",
                        followedEntity.getType(), targetPos, round(player.getYaw()),
                        BaritoneAPI.getSettings().freeLook.value, baritone.getPathingBehavior().isPathing());
            }
            hasDirectionAnchor = false;
            lastFollowedEntity = followedEntity;
        } else {
            double dot = wasDriving && lastFollowedEntity == null
                    ? directionX * lastDirectionX + directionZ * lastDirectionZ
                    : -1.0;
            boolean directionChanged = !wasDriving || !hasDirectionAnchor
                    || lastFollowedEntity != null || dot < DIRECTION_DOT_THRESHOLD;

            double goalDx = lastGoal == null ? Double.POSITIVE_INFINITY : player.getX() - lastGoal.getX();
            double goalDz = lastGoal == null ? Double.POSITIVE_INFINITY : player.getZ() - lastGoal.getZ();
            boolean goalNear = lastGoal == null
                    || goalDx * goalDx + goalDz * goalDz <= GOAL_REFRESH_DISTANCE * GOAL_REFRESH_DISTANCE;

            if (directionChanged) {
                directionAnchorX = player.getX();
                directionAnchorZ = player.getZ();
                lastDirectionX = directionX;
                lastDirectionZ = directionZ;
                hasDirectionAnchor = true;
                ticksSincePlan = 0;
                LOGGER.info("[FBAI][DIRECTION_CHANGED] worldDirection=({}, {}) anchor=({}, {})",
                        round(directionX), round(directionZ), round(directionAnchorX), round(directionAnchorZ));
            }

            if (directionChanged || (goalNear && ticksSincePlan >= 8)) {
                double progress = (player.getX() - directionAnchorX) * directionX
                        + (player.getZ() - directionAnchorZ) * directionZ;
                double targetDistance = Math.max(GOAL_DISTANCE, progress + GOAL_DISTANCE);
                double[] goal = SteeringMath.projectedGoal(
                        directionAnchorX, directionAnchorZ, directionX, directionZ, targetDistance);
                int goalX = (int) Math.round(goal[0]);
                int goalZ = (int) Math.round(goal[1]);
                BlockPos nextGoal = new BlockPos(goalX, player.getBlockY(), goalZ);
                if (!nextGoal.equals(lastGoal)) {
                    baritone.getCustomGoalProcess().setGoalAndPath(new GoalXZ(goalX, goalZ));
                    lastGoal = nextGoal;
                    LOGGER.info("[FBAI][GOAL_DIRECTION] goal={} direction=({}, {}) progress={} cameraAnchorYaw={} bodyYaw={} freeLook={} pathing={}",
                            nextGoal, round(directionX), round(directionZ), round(progress),
                            round(steeringYaw), round(player.getYaw()),
                            BaritoneAPI.getSettings().freeLook.value, baritone.getPathingBehavior().isPathing());
                }
                ticksSincePlan = 0;
            }
            lastFollowedEntity = null;
        }

        // Shoulder Surfing keeps a separate camera object. Follow Baritone's actual
        // player rotation every tick instead of allowing a backward-facing camera.
        try {
            var camera = ShoulderSurfing.getInstance().getCamera();
            camera.setYRot(player.getYaw());
            camera.setXRot(player.getPitch());
        } catch (Throwable cameraFailure) {
            LOGGER.error("[FBAI][CAMERA_SYNC_FAILED] Could not synchronize Shoulder Surfing camera to Baritone body rotation.", cameraFailure);
        }

        diagnosticTicks++;
        if (diagnosticTicks >= 100) {
            diagnosticTicks = 0;
            LOGGER.info("[FBAI][HEARTBEAT] player=({}, {}, {}) bodyYaw={} steeringYaw={} goal={} pathing={} inputClass={} freeLook={} antiCheatCompatibility={}",
                    round(player.getX()), round(player.getY()), round(player.getZ()),
                    round(player.getYaw()), round(steeringYaw), lastGoal,
                    baritone.getPathingBehavior().isPathing(),
                    player.input == null ? "null" : player.input.getClass().getName(),
                    BaritoneAPI.getSettings().freeLook.value,
                    BaritoneAPI.getSettings().antiCheatCompatibility.value);
        }

        lastInputMask = inputMask;
        wasDriving = true;
    }

    private static void releaseControl(String reason) {
        if (wasDriving) {
            try {
                BaritoneAPI.getProvider().getPrimaryBaritone().getCustomGoalProcess().onLostControl();
            } catch (Throwable failure) {
                LOGGER.error("[FBAI][RELEASE_GOAL_FAILED] reason={}", reason, failure);
            }
        }

        try {
            if (originalAllowSprint != null) BaritoneAPI.getSettings().allowSprint.value = originalAllowSprint;
            if (originalAllowParkour != null) BaritoneAPI.getSettings().allowParkour.value = originalAllowParkour;
            if (originalAntiCheatCompatibility != null) BaritoneAPI.getSettings().antiCheatCompatibility.value = originalAntiCheatCompatibility;
            if (originalFreeLook != null) BaritoneAPI.getSettings().freeLook.value = originalFreeLook;
        } catch (Throwable failure) {
            LOGGER.error("[FBAI][SETTING_RESTORE_FAILED] reason={}", reason, failure);
        }

        if (wasDriving) LOGGER.info("[FBAI][RELEASE] reason={} restoredSettings=true", reason);
        wasDriving = false;
        hasDirectionAnchor = false;
        ticksSincePlan = 0;
        lastInputMask = 0;
        lastGoal = null;
        lastFollowedEntity = null;
        steeringYaw = 0.0;
        lastDirectionX = 0.0;
        lastDirectionZ = 0.0;
        directionAnchorX = 0.0;
        directionAnchorZ = 0.0;
        originalAllowSprint = null;
        originalAllowParkour = null;
        originalAntiCheatCompatibility = null;
        originalFreeLook = null;
        rotationGuardLogged = false;
        diagnosticTicks = 0;
    }

    private static double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}