# Fake Being a Baritone Bot AI

Fabric client mod for Minecraft Java 1.20.1. Baritone Fabric 1.10.5 and Shoulder Surfing Reloaded Fabric are bundled inside the distributable. Forge Config API Port remains an external requirement.

## Control architecture

Baritone owns path execution, obstacle avoidance, jumping, parkour and body rotation.

- The integration reads WASD and converts the requested direction into a world-space Baritone goal.
- In coupled-camera mode, the camera yaw is captured when movement starts or the key direction changes. It is deliberately not recalculated from the rotating player body, preventing a camera/body feedback loop from bending the requested path.
- While movement is active, the integration temporarily sets Baritone `freeLook` to `false`, allowing Baritone's native look behavior to rotate the actual player body toward its movement direction. It also synchronizes Shoulder Surfing's separate camera yaw and pitch to the resulting player rotation every tick, so the player no longer runs backward relative to the view. The original `freeLook` and `antiCheatCompatibility` settings are restored when movement is released.
- Shoulder Surfing has independent camera-to-player rotation code. Two narrow compatibility mixins suppress only its coupled-camera yaw/pitch writes and its decoupled `turnPlayerWithCamera` helper while Baritone movement is active. Shoulder Surfing resumes its normal behavior immediately after control is released. The mod does not implement a replacement rotation controller.
- A compatibility mixin prevents Shoulder Surfing from transforming Baritone's already-calculated movement vector a second time.
- A keyboard-input mixin suppresses physical vanilla movement while Shoulder Surfing perspective is active, preventing WASD from competing with Baritone.
- Holding forward while aiming at a living entity follows it; otherwise movement keys define a fixed world-space travel direction.
- Releasing movement keys relinquishes the custom goal and restores Baritone settings.

## Diagnostics

The mod writes tagged diagnostics to the Minecraft log:

- `[FBAI][MODE]`: Shoulder Surfing mode transitions.
- `[FBAI][STEERING_ANCHOR]`: captured camera yaw, body yaw and camera coupling state.
- `[FBAI][GOAL_DIRECTION]` / `[FBAI][GOAL_ENTITY]`: goals sent to Baritone and whether Baritone reports pathing.
- `[FBAI][CAMERA_SYNC_FAILED]`: reports a failure while synchronizing the Shoulder Surfing camera to Baritone's player rotation.
- `[FBAI][ROTATION_GUARD]`: confirms Shoulder Surfing's camera-to-player rotation was suppressed while driving.
- `[FBAI][HEARTBEAT]`: periodic player position, body yaw, steering yaw, active goal, pathing state, input class, freeLook and antiCheatCompatibility states.
- `[FBAI][RELEASE]` and `[FBAI][...FAILED]`: control release and failures restoring control/settings.

When reporting a problem, attach `latest.log` and search for the `[FBAI]` tags.

## Headless simulation

Run `./gradlew simulateSteering` to execute a deterministic simulation of cardinal/diagonal movement, a changing body yaw while the camera is coupled, and goal extension along the original world-space line. The regular Gradle `check` task runs this simulation automatically. This validates the steering math and feedback-isolation invariant without requiring a Minecraft client; it does not replace an in-game runtime test.

## Requirements

- Minecraft Java 1.20.1
- Fabric Loader and Fabric API
- Forge Config API Port for Fabric 1.20.1

## Build

GitHub Actions downloads and verifies the official Baritone Fabric 1.10.5 artifact, nests it in the output JAR, and embeds Shoulder Surfing Reloaded.
