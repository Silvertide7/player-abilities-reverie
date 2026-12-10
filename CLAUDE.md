# Player Abilities: Reverie

A NeoForge mod (Minecraft 1.21.1, NeoForge 21.1.230) implementing the Realms of Reverie ability set on top of the Player Abilities framework mod. Ships the Reverie harvest abilities (see `claude_reference/reverie_port_specs.md` in the player_abilities repo for exact specs), and serves as the public example of building against the Player Abilities API.

Class abilities (Stealth, Shadow Sight, Shadow Step, Smoke Bomb, Pickpocket) live in the separate `player_abilities_classes` project (mod id `pa_classes`), not here.

## Project info

- Mod id: `pa_reverie`
- Base package / group: `net.silvertide.pa_reverie`
- Main mod class: `src/main/java/net/silvertide/pa_reverie/PAReverie.java`
- Depends on `player_abilities` (required, declared in mods.toml). It comes from CurseMaven (`curse.maven:player-abilities-1600309`) in `build.gradle`; the CurseForge file id is `player_abilities_version` in `gradle.properties`. When the framework version bumps, update that id and the `versionRange` in `neoforge.mods.toml`.

## Conventions

- All mod id, name, version, and dependency ranges live in `gradle.properties`.
- Assets go under `src/main/resources/assets/pa_reverie/`.

## Deviations from the original Realms of Reverie spells

Everything is an exact port of the Realms of Reverie source (effects, entities, managers, scanners, recipe type, configs, particles, sounds, formulas), with only these deviations:

- No mana costs (Iron's Spellbooks pipeline) and no mana-regen attribute modifier on Restful Meditation (Iron's attribute). Everything else about the effects is identical, including Peaceful Reverie's +1 Luck.
- Iron's `getSpellPower(level, caster)` maps to `HarvestAbility.spellPower(caster, base, perLevel, level)`: the spell's base power scaled by the framework's `player_abilities:ability_power` attribute via `support/AbilityPower` (multiplier capped at 2.0).
- Iron's cast pipeline (MagicData/AdditionalCastData) maps to the framework's use pipeline (`AbilityAPI.setUseData`/`getUseData`, `onUseTick`, `onUseReleased`/`onUseComplete`).
- Shepherd's Aura runs as a framework aura (`aura/ShepherdsAura`, started from the ability) instead of the source's MobEffect, using the aura's own radius: 10/15/20 blocks from the player, not scaled by `ability_power` (the source scaled a box up to 36). Heal (still `ability_power`-scaled), boons and flock cap are the same, but milk can't clear it and it doesn't persist across logout.
- Rain Dance (Petrichor) was redesigned by the user as a moving aura (`aura/RainDanceAura`): 1s charged cast, radius 3/4/5 (not scaled by `ability_power`, so the owner's ring shows the real radius), 20/30/40s, pulsing every 4 ticks around the player. Each pulse wets all dry farmland in range, and each unripe crop has a chance to grow one stage, giving about 0.4 stages/s scaled by `ability_power` (the source's channel averaged the same per-crop rate).
- Cooldowns the user rebalanced after the port: Caisson 600s (source had a 30s test value), Hunter's Mark 300s (source 120s).
- Farmer's Delight and Quality API are compileOnly + localRuntime at build time (ephemeral foods use FD's Nourishment effect; Feast of Life reads the Quality API tier level of the food). Both are optional at runtime: Farmer's Delight is declared `type="optional"` and so is Quality API (`[1.7.0,)`); each is reached only through a `ModList.isLoaded`-gated bridge (`FarmersDelightCompat`/`QualityApiCompat`) whose real dependency reference lives in a nested class touched only when the mod is present, so the pack runs standalone.

## Build & run

- `./gradlew build` — build the mod jar (output in `build/libs/`).
- `./gradlew runClient` / `./gradlew runServer` — launch a dev instance.
- `./gradlew runGameTestServer` — run the game tests in `src/test` (a separate dev-only mod, `pa_reverie_test`, never packaged in the jar). It loads only Player Abilities, with a stand-in `realmsofreverie:axe_speed` attribute.

---

# Reusable Engineering Standards

The sections below are project-agnostic.

## Code Style

**Never write comments.** No inline `//` comments, no `/* */` blocks, no javadoc, no leading explanatory headers on methods or fields. Code must be self-documenting through naming alone.

- Variable names describe what the value *is* (e.g. `armorCoveragePercent`, not `acp` with a comment).
- Method names describe what they *do* and under what conditions (e.g. `applyMultiplierIfAttackerIsPlayer`, not `applyBonus` with a comment explaining the player check).
- Extract a well-named helper method instead of writing a comment to explain a block.
- Constants get descriptive names that encode their meaning and unit (e.g. `KNIGHTMETAL_BONUS_DAMAGE_AT_FULL_ARMOR`, not `MAX` with a `// 2.0 vs fully-armored target` comment).
- If a name would need a comment to explain it, rename it until it doesn't.

Existing files may still contain comments and javadoc — leave them in place when editing unrelated code, but do not add new ones and prefer to delete obsolete ones when touching the surrounding code.

**Never leave dead code.** No unused methods, fields, classes, parameters, or imports. No "escape hatch" or "just in case" code. No commented-out blocks. If it's not called, delete it — the git history is the archive.

## Code Review

When asked to review code, do a "pass", check for issues, or otherwise audit a recent change, do **two** passes in order:

1. **Self-audit first.** Read the diff yourself. Fix the obvious — dead code, comments, naming, anything that violates the Code Style rules above. Report findings.
2. **Then spawn an independent reviewer** via the `/code-review` skill or a fresh agent. Give it only the diff and the goal, no context about why you made the choices you did. That catches the bugs you would otherwise rationalize away.
3. **Write to audit.md** Write the findings from the audit to audit.md in the claude_reference folder so we can checkmark them as we complete them.
4. **Project Problems check** by running a whole project search in the problems / project tab. Have the user download and put this file into the claude_reference/problems to check. Ask before deploys if we should do this.
   Don't skip step 2 because step 1 looked clean — the value of the independent reviewer is exactly that it doesn't share your blind spots.

## Version Control

**The user handles commits in git.** Never run `git add`, `git commit`, or `git push` — and don't suggest doing so — unless the user explicitly asks. Wrap up work by reporting what changed; staging and pushing are the user's job.
