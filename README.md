# Fake Being a Baritone Bot AI

Fabric client mod for Minecraft Java 1.20.1. The final distributable embeds the official Baritone Fabric mod as a nested JAR. Shoulder Surfing Reloaded is integrated through its official Fabric API.

## Requirements
- Minecraft Java 1.20.1
- Fabric Loader
- Fabric API
- Shoulder Surfing Reloaded **Fabric** 1.20.1-5.3.1 or newer
- Forge Config API Port for Fabric 1.20.1

**Important:** the Forge JAR supplied as the original reference cannot run as a native Fabric mod. Use the official Fabric build of Shoulder Surfing Reloaded for 1.20.1. Do not put the Forge build in a Fabric instance.

Baritone Fabric 1.10.5 is bundled inside this mod. Do not install a separate Baritone JAR.

## Controls and behavior
- There is no separate B toggle. Entering Shoulder Surfing's actual shoulder-surfing perspective activates the Baritone steering layer; leaving that perspective disables it and releases the steering goal.
- WASD is translated into all eight directions relative to the **current Shoulder Surfing camera yaw**. Turning the camera while holding a movement key updates the world-space destination.
- Diagonal input is normalized so it does not create a longer goal vector than straight input.
- Releasing all movement keys releases only this mod's Baritone custom-goal process. Normal Baritone commands remain available.
- Sprint permission follows the sprint key. Baritone parkour is enabled while this steering layer is driving, then the previous settings are restored.

## Build
GitHub Actions downloads the official Baritone API artifact for compilation and embeds it in the final JAR. Shoulder Surfing is a runtime dependency and is accessed through its public API.

## Testing note
The project can verify compilation and packaging automatically. Actual in-game movement, camera turning, and obstacle handling still need to be tested in the target Minecraft instance.
