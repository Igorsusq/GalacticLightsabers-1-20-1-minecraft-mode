# GeckoLib Plo Koon preview validation

This branch freezes the `1a43b8c` implementation separately from the active PR #6 so ongoing edits to the PR do not cancel the prototype's CI.

## Automated checks

- Compile and run the existing isolated combat checks on Java 17, including the new NPC strike age, blade sample freshness, and ally lane arbitration assertions.
- Build with Forge 47.2.0 and GeckoLib 4.8.6; check the packaged geometry, animations, and every referenced bone and timestamp.
- Confirm both source ZIP and JAR are uploaded by Actions.

## Manual Minecraft checks (not yet run)

1. Install the same mod build on both sides (network protocol 28), GeckoLib 4.8.6 for Forge 1.20.1, and PlayerAnimator as before. Launch with the normal renderer; check NPC training, attacks, blocks, and saber holstering.
2. In a separate client profile add JVM option `-Dgalacticlightsabers.experimentalGeoPlo=true`, restart, summon Plo Koon and verify the original skin and arm/leg geometry. Check idle, walk, ready, ready walk, guard, push, repeated cuts, left/right hands and both belt mounts. Watch the grip and item orientation in F5 and close range.
3. Test training against a player and duels with Maul and Sidious, including cancellation, interrupted hits, late tracking, and multiple allies. Verify that visuals never determine damage or change stamina.
4. Check a dedicated-server connection, then remove the JVM switch and repeat a normal render smoke test. Do not promote the experimental renderer to the default before visual testing confirms the held-item and pose behavior.
