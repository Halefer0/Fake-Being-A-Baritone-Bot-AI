# Fake Being a Baritone Bot AI

Fabric client mod for Minecraft Java 1.20.1. Baritone Fabric 1.10.5 and Shoulder Surfing Reloaded Fabric are bundled inside the distributable. Forge Config API Port remains an external requirement.

## Control architecture

Baritone is the only movement and pathfinding controller while Shoulder Surfing perspective is active.

- A dedicated KeyboardInput mixin suppresses physical vanilla movement input while the mode is active: forward, back, left, right, jump and sneak.
- The mixin does not target Baritone's PlayerMovementInput. Baritone's own input override handler replaces vanilla keyboard input while it owns a path, so its generated movement remains enabled.
- WASD is still read from physical key bindings by the steering controller to determine the requested world-space destination.
- Shoulder Surfing is used only to read perspective/camera orientation. It does not own or rewrite movement input.
- Baritone's path executor handles movement, body rotation, obstacle avoidance, jumping, parkour and route correction.
- Releasing all movement keys releases this mod's custom-goal control; vanilla movement remains locked until Shoulder Surfing perspective is turned off.
- The lock is applied directly during the vanilla input tick, preventing physical movement during the handoff to Baritone.

## Requirements

- Minecraft Java 1.20.1
- Fabric Loader and Fabric API
- Forge Config API Port for Fabric 1.20.1

## Build

GitHub Actions resolves the official Fabric build of Shoulder Surfing from Modrinth Maven, nests it in the output JAR, and embeds Baritone Fabric 1.10.5. It verifies that the vanilla-input lock mixin is present and that no Shoulder Surfing movement-input mixin is included.
