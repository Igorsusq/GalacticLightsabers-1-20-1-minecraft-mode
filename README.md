# Galactic Lightsabers

Minecraft Forge 1.20.1 mod starter project. Java 17, Forge 47.2.0.

## Current prototype
- Four registered lightsabers: blue, green, red and purple.
- Dedicated creative tab.
- R key sends a server packet to toggle the held lightsaber.
- Toggle state is stored on the ItemStack and synchronized by normal inventory updates.
- Base attack damage is configured to 10 points (5 hearts).
- Four custom hilts, animated blades and original synthesized sounds (separate Sith set).
- GitHub Actions builds the mod and uploads the JAR artifact.

## Build
Run `gradle build` with Gradle 8.8 and Java 17, or push to GitHub and download the artifact from Actions.

## Next steps
PlayerAnimator stances and attack animations (not implemented yet).
