# Fake Being a Baritone Bot AI

Fabric client mod for Minecraft Java 1.20.1. The final distributable embeds the official Baritone Fabric standalone mod as a Fabric nested JAR, so **you install only this one mod JAR** (alongside Fabric Loader and Fabric API).

## Requirements
- Minecraft Java 1.20.1
- Fabric Loader
- Fabric API

Baritone Fabric 1.20.1 v1.10.5 is bundled inside the output JAR. Do not install a separate Baritone JAR.

## Controls
- Press **B** to enable/disable the manual-movement-to-Baritone mode.
- WASD directions are translated into Baritone goals. The directional basis is captured when a movement session begins, avoiding feedback from Baritone's own player rotations; release all movement keys to end the session, then face a new direction to start another.
- Baritone's normal commands and pathfinding features are supplied by the embedded Baritone mod.

## Build
GitHub Actions downloads the official Baritone API artifact for compilation and the official API Fabric mod artifact for embedding. The workflow verifies both SHA-256 checksums and checks that the nested Baritone JAR is present in the final distributable.

## Scope
The embedded Baritone engine is the upstream Fabric build for Minecraft 1.20/1.20.1. The custom WASD steering layer in this repository is separate code and still requires in-game functional testing; a successful build alone does not prove that all movement interactions behave correctly.
