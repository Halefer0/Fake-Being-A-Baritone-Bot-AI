# Fake Being a Baritone Bot AI

Fabric client mod for Minecraft Java 1.20.1. Baritone Fabric 1.10.5 and Shoulder Surfing Reloaded Fabric are bundled inside the distributable. Forge Config API Port remains an external requirement.

## Control architecture

Baritone is the only movement and pathfinding controller while Shoulder Surfing perspective is active.

- A dedicated KeyboardInput mixin suppresses physical vanilla movement input while the mode is active: forward, back, left, right, jump and sneak.
- Baritone replaces the player's normal input with its own `baritone.utils.PlayerMovementInput` while it owns movement.
- Shoulder Surfing's `InputHandler.updateMovementInput` normally rotates the active input vector relative to its camera and can also update player rotation. The compatibility mixin detects Baritone's input class and cancels that transformation, preserving Baritone's path executor commands.
- WASD is still read from physical key bindings by the steering controller to determine the requested world-space destination.
- Shoulder Surfing remains responsible for camera and perspective; Baritone handles path execution, movement, obstacle avoidance, jumping and parkour.
- Releasing all movement keys releases this mod's custom-goal control; vanilla movement remains locked until Shoulder Surfing perspective is turned off.

## Requirements

- Minecraft Java 1.20.1
- Fabric Loader and Fabric API
- Forge Config API Port for Fabric 1.20.1

## Build

GitHub Actions resolves the official Fabric build of Shoulder Surfing from Modrinth Maven, nests it in the output JAR, and embeds Baritone Fabric 1.10.5. The build verifies both the vanilla-input lock and the Baritone/Shoulder Surfing input-compatibility mixin.
