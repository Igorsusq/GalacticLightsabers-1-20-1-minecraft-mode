# Galactic Lightsabers

Minecraft Forge 1.20.1 mod starter project. Java 17, Forge 47.2.0.

## Current prototype
- Four registered lightsabers: blue, green, red and purple.
- Dedicated creative tab.
- R key sends a server packet to toggle the held lightsaber.
- Toggle state is stored on the ItemStack and synchronized by normal inventory updates.
- Base attack damage is configured to 10 points (5 hearts).
- Red sabers use a distinct placeholder sound set.
- GitHub Actions builds the mod and uploads the JAR artifact.

## Build
Run `gradle build` with Gradle 8.8 and Java 17, or push to GitHub and download the artifact from Actions.

## Important prototype limitations
This is the first gameplay/code scaffold, not the finished visual release. The current item models use generated placeholder textures. Smooth blade extension, custom 3D hilts, persistent hum loops, swing/impact sound assets, and PlayerAnimator body animations are the next implementation pass. PlayerAnimator is declared as an optional client dependency; it must be installed in the client mods folder when its integration is added. Do not redistribute ripped Star Wars film audio; use licensed assets or original sound design.
