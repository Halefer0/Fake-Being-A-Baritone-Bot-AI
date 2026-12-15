# Fake Being a Baritone Bot AI

Fabric client mod for Minecraft 1.20.1. It routes manual eight-direction WASD movement through the official Baritone pathfinder.

## Requirements
- Minecraft Java 1.20.1
- Fabric Loader and Fabric API
- **Baritone Fabric 1.20.1 v1.10.5** installed as a separate mod: https://github.com/cabaletta/baritone/releases/download/v1.10.5/baritone-api-fabric-1.10.5.jar

## Controls
- Press **B** to enable/disable automatic Baritone movement.
- While enabled, WASD is translated into one of eight directional goals. A changed direction replaces the previous goal; releasing all movement keys releases this mod's custom-goal process.
- Baritone parkour is enabled while this mode is controlling movement.
- Sprint permission follows the player's sprint key.
- Original Baritone sprint/parkour settings are restored when movement control is released.
- Baritone's normal `#` commands remain available through the separately installed Baritone mod.

## Build
The GitHub Actions workflow downloads the official Baritone 1.20.1 Fabric API jar and builds with Java 17.

## About the supplied Shoulder Surfing JAR
The uploaded file is the Forge build of Shoulder Surfing Reloaded, a camera mod, not Baritone. The upstream Shoulder Surfing project has a Fabric 1.20.1 source branch. This repository currently implements the Baritone movement layer; it does not yet bundle the Shoulder Surfing camera port.
