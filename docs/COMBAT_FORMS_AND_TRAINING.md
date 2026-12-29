# Combat Forms and Plo Koon Training — implementation plan

Target: Minecraft Java 1.20.1, Minecraft Forge 47.x, Java 17.
Project: Galactic Lightsabers.
Status: design specification; this commit does not claim that the combat forms, radial screen, or Plo Koon trainer are implemented.

## Existing project constraints

- Keep the existing lightsaber item, server-authoritative active state, R toggle, blade-extension item property, Jedi/Sith sound sets, creative tab, and resource validation.
- PlayerAnimator is already declared in build.gradle as a Forge dependency. SaberAnimations currently registers one generic guard pose and two generic swing clips. Replace/extend this rather than adding a second animation framework.
- Existing saber activation uses a server packet and stores active/toggle state on the ItemStack. Any NPC/training automation must use the same authoritative LightsaberItem state API so the hum sound and blade animation continue to work.
- Preserve the existing four saber colors, four hilt models, and 40 blade-frame assets.

## Combat-form catalogue

The wheel has seven primary sectors. Form V has two selectable specializations, Shien and Djem So, shown as a nested choice after selecting sector V.

| Form | Display name | Animation language | Combat identity |
|---|---|---|---|
| I | Shii-Cho | Broad horizontal and diagonal cuts, open guard, deliberate parries | Foundational form; crowd control |
| II | Makashi | One-handed fencing guard, precise thrusts, short parries, feints | Duel-focused precision |
| III | Soresu | Compact guard, tight deflections, minimal movement, guarded counter | Defensive endurance |
| IV | Ataru | Dynamic turns, leaps, spins and attacks from changing angles | Mobile acrobatic offense |
| V-A | Shien | Deflection-oriented guard and redirection motions | Blaster-deflection emphasis |
| V-B | Djem So | Strong two-handed cuts, forceful follow-through, counterattacks | Power and counter-offense |
| VI | Niman | Balanced transitions and mixed combinations | Adaptable generalist form |
| VII | Juyo / Vaapad | Fast, aggressive chained strikes, angular transitions | High-pressure offense; Vaapad is a distinct specialization |

Terminology note: the wheel has seven primary forms, while Form V exposes two substyles. Do not silently collapse Shien and Djem So into one animation set.

## Radial form-selection screen

Reference: user-provided screenshot of a circular seven-sector menu.

- Implement as a custom client-side Minecraft Screen, not as a static texture.
- Dark navy/near-black background, thin metallic-blue circular outlines, restrained gold accents, seven equal sectors, clear Roman numerals and localized labels.
- Center panel shows the selected form name, short combat description, and any Form V specialization choice.
- Each sector can show a small pose/icon. Use original mod artwork or simple vector-like silhouettes; do not make the screen depend on external image URLs.
- T opens the wheel. Mouse movement selects a sector; left click or releasing T confirms. Escape closes without changing the current form.
- Keyboard/controller accessibility: allow arrow-key sector navigation and Enter confirmation.
- Show a short help line at the bottom (select / confirm / cancel).
- Do not pause the game while the screen is open in multiplayer; selection is a client UI action followed by a server packet.

## Combat-form state and networking

Introduce a stable enum/ID for the selected form, with Form V specialization represented explicitly (for example SHIEN and DJEM_SO). Keep selection separate from saber activation.

- Store the selected form as player persistent data on the server so it survives relogging.
- Send a serverbound selection packet with a validated enum ID; reject unknown IDs and invalid state transitions.
- Synchronize the selected form to tracking clients so third-person animations match for all players.
- Do not trust client-supplied damage, cooldowns, or animation completion.
- Keep the existing R key dedicated to saber activation. T opens the form wheel; configurable key mappings should avoid hard-coded input handling.

## Animation architecture (PlayerAnimator)

Build one reusable animation layer per player and select clips by form, weapon hand, and action. Keep idle/guard loops separate from one-shot attacks, parries, dodges, and transitions.

Minimum animation set per form:
- idle/ready stance;
- primary attack;
- secondary attack or combo follow-up;
- parry/block;
- recovery/return-to-guard.

Form-specific animation notes:
- Shii-Cho: wide cuts alternating horizontal and diagonal arcs.
- Makashi: one-handed point-forward guard, short thrust, precise wrist/arm parry, feint.
- Soresu: close guard, small deflections, compact counter.
- Ataru: spinning attack and jump/landing transitions; gate acrobatic clips on grounded/airborne state and avoid forcing unsafe movement.
- Shien: angled deflection and redirect.
- Djem So: heavy two-handed strike and counter-swing.
- Niman: blended transitions and mixed attack chain.
- Juyo/Vaapad: fast linked cuts with a controlled recovery pose.

Animation clips should not override locomotion unnecessarily. Blend/fade between clips, reset cleanly on weapon swap, death, swimming, elytra flight, GUI state, or deactivation. Provide graceful fallback when PlayerAnimator is unavailable. First-person hand rendering needs separate consideration; PlayerAnimator third-person body poses alone do not guarantee first-person weapon animation.

## Plo Koon training sequence

Plo Koon training behavior is a separate trainer/NPC feature. The repository currently has no dedicated Plo Koon entity/training controller in the inspected source packages; do not attach this behavior to an unrelated entity.

Expected server-side state machine:
1. IDLE: lightsaber is inactive. No hum loop.
2. STARTING: training starts; choose a random delay uniformly from 20 to 100 game ticks (1–5 seconds) on the server.
3. IGNITING: activate the NPC's held LightsaberItem through the existing state API; normal blade extension and Jedi sound behavior should play.
4. TRAINING: run the configured form's guard/attack/parry animation sequence.
5. STOPPING: immediately set the saber inactive when training completes, is interrupted, the NPC dies, loses the saber, unloads, or the world shuts down.
6. IDLE: clear timers and transient animation state.

Additional requirements:
- The NPC must never spawn with an active blade.
- Random delay is selected once per training session, not rerolled every tick.
- Use server game time/ticks, not wall-clock timers.
- Ensure stop/cleanup is idempotent and always stops the hum sound through the normal active-state transition.
- Define how training is started and ended (interaction, AI goal, scripted scene, or command) before implementing the NPC. Do not invent an incomplete trainer entity as part of the player combat-form implementation.

## Implementation milestones

1. Add combat-form enum/data model, server validation, and synchronization.
2. Add radial selection screen and T key mapping; verify cancel/confirm and multiplayer synchronization.
3. Add PlayerAnimator guard/attack/parry clips one form at a time, starting with Shii-Cho and Makashi.
4. Add remaining form clips and Form V specialization.
5. Implement Plo Koon as a dedicated NPC/training controller once the NPC spawn/model/AI approach is agreed.
6. Run Forge build and in-game tests after each milestone; retain logs and screenshots for regressions.

## Acceptance checks

- Existing lightsaber activation on R, blade extension/retraction, hum, Jedi/Sith sounds, item models and creative tab still work.
- T opens the radial menu; Escape does not alter the selected form.
- All primary sectors and both Form V specializations can be selected.
- Selected form persists and is synchronized to tracking clients.
- Third-person idle/attack/parry animations correspond to the selected form and blend back to normal movement.
- Plo Koon remains unlit before training, ignites only after the server-selected 1–5 second delay, and immediately retracts when training ends or is interrupted.
- Build passes with PlayerAnimator present and the mod still loads gracefully without the optional animation library.
