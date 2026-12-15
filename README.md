# Fake Being a Baritone Bot AI

Fabric client mod for Minecraft Java 1.20.1. The distributable embeds both Baritone Fabric and Shoulder Surfing Reloaded Fabric as nested mods. You do not install a separate Shoulder Surfing JAR.

## Requirements
- Minecraft Java 1.20.1
- Fabric Loader
- Fabric API
- Forge Config API Port for Fabric 1.20.1

## Integrated Shoulder Surfing build
The custom JAR supplied for this project is a Forge build and cannot be loaded directly by Fabric. Its custom `BtpStyleInput` behavior was inspected and ported into a Fabric mixin. The camera implementation is bundled from the matching Shoulder Surfing Reloaded 1.20.1-5.3.1 Fabric build, inside this mod JAR. This preserves the custom input transformation while using Fabric-compatible platform entrypoints and mixins.

Forge Config API Port remains an external requirement because the bundled Shoulder Surfing Fabric build uses it for client configuration.

Baritone Fabric 1.10.5 is also bundled. Do not install a separate Baritone or Shoulder Surfing JAR.

## Controls and behavior
- Entering Shoulder Surfing's shoulder-surfing perspective activates Baritone steering; leaving it disables steering.
- WASD is translated into eight directions relative to the live Shoulder Surfing camera yaw.
- Turning the camera while holding a movement key updates the Baritone destination.
- The supplied custom BTP-style input transformation is applied when the camera is coupled and the look is not following the crosshair target.
- Sprint follows the sprint key; Baritone parkour is enabled while driving.
- Releasing all movement keys releases this mod's custom-goal control without cancelling ordinary Baritone commands.

## Build
GitHub Actions resolves the official Fabric build of Shoulder Surfing from Modrinth Maven, nests it in the output JAR, and embeds Baritone Fabric 1.10.5.
