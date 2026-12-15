# Fake Being a Baritone Bot AI

Fabric client mod for Minecraft Java 1.20.1. The distributable embeds Baritone Fabric and Shoulder Surfing Reloaded Fabric as nested mods. You do not install separate Baritone or Shoulder Surfing JARs.

## Requirements
- Minecraft Java 1.20.1
- Fabric Loader
- Fabric API
- Forge Config API Port for Fabric 1.20.1

## Integrated mods
The Shoulder Surfing Reloaded Fabric build is bundled inside this mod. Baritone Fabric 1.10.5 is also bundled. Do not install separate Baritone or Shoulder Surfing JARs.

## Controls and behavior
- Entering Shoulder Surfing's shoulder-surfing perspective activates Baritone steering; leaving it disables steering.
- WASD is translated into eight directions relative to the live Shoulder Surfing camera yaw, sampled every client tick.
- Forward, backward, left, right and diagonal movement use the camera's actual horizontal basis, including the correct right/left strafe direction.
- Turning the camera while holding a movement key updates the Baritone destination.
- No mixin modifies Shoulder Surfing's movement input. Its own input handling remains untouched.
- Looking at a living entity while moving forward makes Baritone follow that entity.
- Sprint follows the sprint key; Baritone parkour is enabled while driving.
- Releasing all movement keys releases this mod's custom-goal control without cancelling ordinary Baritone commands.

## Build
GitHub Actions resolves the official Fabric build of Shoulder Surfing from Modrinth Maven, nests it in the output JAR, and embeds Baritone Fabric 1.10.5.
