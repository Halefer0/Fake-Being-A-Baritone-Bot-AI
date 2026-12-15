# Fake Being a Baritone Bot AI

Fabric client mod for Minecraft Java 1.20.1. Baritone Fabric and Shoulder Surfing Reloaded Fabric are bundled inside the distributable. Forge Config API Port remains an external requirement.

## Controls and behavior
- Entering Shoulder Surfing's shoulder-surfing perspective activates Baritone steering; leaving it disables steering.
- WASD maps to eight directions relative to the Shoulder Surfing camera.
- In coupled-camera mode, the direction basis is held stable for the current key combination so Baritone's own body rotation cannot feed back into the camera-relative input and bend a left/right path diagonally toward forward.
- When the camera is decoupled, its live yaw is used, since Baritone's body rotation does not rotate that camera.
- The bundled BTP-style input mixin is retained: in coupled mode, and when not looking-following a crosshair target, it normalizes Shoulder Surfing movement input to forward while Baritone handles the path.
- Baritone controls body rotation to follow its path. Its native look controller remains enabled for mining, placing and combat, and returns to path rotation afterward.
- Looking at a living entity while moving forward makes Baritone follow it using a normal Baritone path.
- Sprint follows the sprint key; parkour remains enabled while steering.
- Releasing all movement keys releases this mod's custom-goal control without cancelling ordinary Baritone commands.

## Requirements
- Minecraft Java 1.20.1
- Fabric Loader and Fabric API
- Forge Config API Port for Fabric 1.20.1

## Build
GitHub Actions resolves the official Fabric build of Shoulder Surfing from Modrinth Maven, nests it in the output JAR, and embeds Baritone Fabric 1.10.5.
