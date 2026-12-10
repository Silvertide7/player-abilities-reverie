1.4.0
---
- Add 12 player attributes that each tune one Woodcutting ability, so a skill tree can sell small modifier nodes next to the ability they change. All default to 0, and at 0 every ability behaves exactly as before.
  - `pa_reverie:momentum_hold_seconds` (0–30): extra seconds Feller's Momentum holds before it starts to decay.
  - `pa_reverie:momentum_surge_chance` (0–1): chance a log gives 2 stacks of Feller's Momentum instead of 1, still capped at max.
  - `pa_reverie:felling_blow_charges` (0–3): extra Felling Blow charges. Each charge still needs a full meter.
  - `pa_reverie:felling_blow_extra_logs` (0–256): added to the largest tree Felling Blow can fell.
  - `pa_reverie:felling_blow_refund` (0–10): stacks of Feller's Momentum given back after a fell finishes.
  - `pa_reverie:split_the_grain_chance` (0–1): added to Split the Grain's bonus log chance, up to 100%.
  - `pa_reverie:canopy_leap_charges` (0–3): extra Canopy Leap charges.
  - `pa_reverie:canopy_leap_log_recovery` (0–10): extra seconds each hand-chopped log takes off Canopy Leap's cooldown. With charges it refills the next one.
  - `pa_reverie:canopy_leap_range` (0–32): blocks added to how far away Canopy Leap can target a tree, still capped at 64.
  - `pa_reverie:woodsong_radius` (0–24): blocks added to Woodsong's scan radius, still capped at 40.
  - `pa_reverie:woodsong_yield` (0–2): bonus multiplier on Woodsong's logs, leaves, sticks and saplings.
  - `pa_reverie:woodsong_momentum` (0–10): stacks of Feller's Momentum granted when a Woodsong channel completes, if you have Feller's Momentum.
- Shepherd's Aura is now a Player Abilities aura instead of a potion effect. It shows on the HUD status list with a timer, milk no longer clears it, and it ends on death or logout. Its reach is now 10/15/20 blocks around you at levels 1/2/3 and no longer grows with ability power. Healing, boons and the flock cap are unchanged.
- Petrichor (Rain Dance) is now an aura that follows you instead of a 10-second channel where you stand still. After a 1-second cast, rain falls in a 3/4/5-block radius around you (levels 1/2/3) for 20/30/40 seconds, wetting farmland and growing crops wherever you walk. Crops under the rain grow about 0.4 stages a second, scaled by ability power. You see a ring showing where the rain falls. The cooldown is unchanged.
- Long Reach now adds 0.1/0.2 blocks of block reach per Feller's Momentum stack at levels 1/2, up to 1/2 blocks at full (was 0.05/0.1, up to 0.5/1).
- Woodsong no longer drops item stacks larger than their normal size when your inventory is full.
- Upgrading: a Shepherd's Aura that was active when a player logged out under 1.3.0 is gone when they log back in (the cooldown stays). Shepherd's Aura and Petrichor now also end when you leave the End. Datapacks that referenced the old `pa_reverie:shepherds_aura` effect, or set `use_ticks` for Petrichor's old 10-second channel, need updating.
- Requires Player Abilities 1.7.0 or newer.

1.3.0
---
- Add Woodsman's Stride, a two-level Woodcutting passive. Each stack of Feller's Momentum adds 1%/2% movement speed at levels 1/2, up to 10%/20% at full, and full Momentum lets you step up whole blocks without jumping.
- Add Long Reach, a two-level Woodcutting passive. Each stack of Feller's Momentum adds 0.05/0.1 blocks of block reach at levels 1/2, up to 0.5/1 block at full.
- Both passives' numbers can be changed per level with `resource_attribute_grants` in their Player Abilities datapack config. Each entry needs `"resource": "pa_reverie:fellers_momentum"`, and the list replaces all of the passive's built-in grants. Toggling either off removes its bonus at once.
- Requires Player Abilities 1.6.0 or newer.