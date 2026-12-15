# Fake Being a Baritone Bot AI

Fabric client mod for Minecraft Java 1.20.1. Baritone Fabric 1.10.5 and Shoulder Surfing Reloaded Fabric are bundled inside the distributable. Forge Config API Port remains an external requirement.

## Architecture

**Baritone is the only movement and pathfinding controller.** Shoulder Surfing is included only for its camera, perspective, and look-rotation features.

- No Shoulder Surfing movement-input mixin is installed.
- No code rewrites, normalizes, or redirects Shoulder Surfing's WASD movement input.
- While Shoulder Surfing perspective is active, this mod reads the player's requested direction and camera yaw, then submits a world-space destination to Baritone's custom-goal process.
- Baritone's own path executor handles movement, body rotation, obstacle avoidance, jumping, parkour, and route correction.
- Camera coupling cannot feed back into a second movement conversion layer because that layer has been removed.
- In coupled-camera mode, the direction basis remains stable for the current key combination; in decoupled mode, the camera yaw is sampled live.
- Looking at a living entity while moving forward makes Baritone follow it using a normal Baritone path.
- Sprint follows the sprint key; parkour is enabled while steering.
- Releasing all movement keys releases this mod's custom-goal control without cancelling unrelated Baritone commands.

## Requirements

- Minecraft Java 1.20.1
- Fabric Loader and Fabric API
- Forge Config API Port for Fabric 1.20.1

## Build

GitHub Actions resolves the official Fabric build of Shoulder Surfing from Modrinth Maven, nests it in the output JAR, and embeds Baritone Fabric 1.10.5. The output does not contain a Shoulder Surfing input mixin.
