# Fake Being a Baritone Bot AI

Fabric client mod for Minecraft Java 1.20.1. Baritone Fabric 1.10.5 and Shoulder Surfing Reloaded Fabric are bundled inside the distributable. Forge Config API Port remains an external requirement.

## Control architecture

Baritone owns path execution, obstacle avoidance, jumping, parkour and the player's real body rotation.

- The integration reads WASD and captures the Shoulder Surfing camera yaw as a world-space steering reference. This is read-only: the integration never changes camera yaw or pitch.
- In coupled-camera mode, the captured yaw remains fixed while Baritone turns the body, preventing body rotation from feeding back into the requested path.
- While movement is active, the integration temporarily sets Baritone `freeLook` to `false`, so Baritone applies its native rotations to the actual local player body. The player's yaw/pitch are not faked through a camera transform.
- Two narrow compatibility mixins prevent Shoulder Surfing's coupled-camera yaw/pitch writes and its decoupled `turnPlayerWithCamera` helper from overwriting Baritone's body rotation while movement is active. They do not rotate, synchronize, or otherwise modify the Shoulder Surfing camera. Shoulder Surfing resumes normal camera-to-player behavior immediately after control is released.
- A compatibility mixin prevents Shoulder Surfing from transforming Baritone's already-calculated movement vector a second time.
- A keyboard-input mixin suppresses physical vanilla movement while Shoulder Surfing perspective is active, preventing WASD from competing with Baritone.
- Holding forward while aiming at a living entity follows it; otherwise movement keys define a fixed world-space travel direction.
- Releasing movement keys relinquishes the custom goal and restores Baritone settings.

## Diagnostics

The mod writes tagged diagnostics to the Minecraft log:

- `[FBAI][MODE]`: Shoulder Surfing mode transitions.
- `[FBAI][STEERING_ANCHOR]`: captured camera yaw and actual body yaw. Camera yaw is read-only.
- `[FBAI][GOAL_DIRECTION]` / `[FBAI][GOAL_ENTITY]`: goals sent to Baritone and whether Baritone reports pathing.
- `[FBAI][ROTATION_GUARD]`: confirms Shoulder Surfing's camera-to-player rotation was suppressed while driving; the camera itself is not modified.
- `[FBAI][HEARTBEAT]`: periodic player position, body yaw, steering yaw, active goal, pathing state, input class, freeLook and antiCheatCompatibility states.
- `[FBAI][RELEASE]` and `[FBAI][...FAILED]`: control release and failures restoring control/settings.

When reporting a problem, attach `latest.log` and search for the `[FBAI]` tags.

## Headless simulation

Run `./gradlew simulateSteering` to execute a deterministic simulation of cardinal/diagonal movement, a changing body yaw while the camera is decoupled from steering, and goal extension along the original world-space line. The regular Gradle `check` task runs this simulation automatically. This validates the steering math and feedback-isolation invariant without requiring a Minecraft client; it does not replace an in-game runtime test.

## Requirements

- Minecraft Java 1.20.1
- Fabric Loader and Fabric API
- Forge Config API Port for Fabric 1.20.1

## Build

GitHub Actions downloads and verifies the official Baritone Fabric 1.10.5 artifact, nests it in the output JAR, and embeds Shoulder Surfing Reloaded.
