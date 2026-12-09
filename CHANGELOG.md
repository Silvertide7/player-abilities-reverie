1.2.0
---
- The Rogue class abilities (Stealth, Shadow Sight, Shadow Step, Smoke Bomb, Pickpocket), the "Class" category and the `stealth_backstab_damage` attribute have moved to the separate Player Abilities: Classes mod. Their ids change from `pa_reverie:*` to `pa_classes:*`, so packs must install that mod and update class trees and any attribute references.
- Add Split the Grain, a three-level Woodcutting passive. While Feller's Momentum is full, each log you chop with an axe also breaks more logs of the same kind above it, following the trunk upward.
  - Level 1 breaks 1 extra log half the time, level 2 always breaks 1, and level 3 breaks 2 plus a 50% chance of a third. At level 3 the extra logs go straight to you.
  - Each extra log is broken as if by hand and costs axe durability. Splitting stops before the axe would break and at any log you aren't allowed to break.
  - It doesn't spend Momentum, extra logs grant no Momentum stacks, and it never triggers on logs Felling Blow brings down.
  - Extra logs, bonus chance and the level that delivers logs are in the server config.
- Add Keen Edge, a two-level Woodcutting passive. While Feller's Momentum is full, chopping a log with an axe has a 30%/60% chance at levels 1/2 to cost no durability. It doesn't spend Momentum and doesn't apply to Felling Blow. The chances are in the server config.
- Canopy Leap's cooldown drops by 1 second for each log you break by hand. Logs from Felling Blow and Split the Grain don't count.