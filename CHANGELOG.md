1.2.0
---
- The Rogue class abilities (Stealth, Shadow Sight, Shadow Step, Smoke Bomb, Pickpocket), the "Class" category and the `stealth_backstab_damage` attribute have moved to the separate Player Abilities: Classes mod. Their ids change from `pa_reverie:*` to `pa_classes:*`, so packs must install that mod and update class trees and any attribute references.
- Shadow Sight no longer hides Deep Sight's fog.


1.1.1
---
- Stealth: falling, fire, lava, magma blocks, campfires, poison and starvation no longer end Stealth outright. Each point of damage taken (after armor and enchantments) drains 5 concealment instead, so 20 damage empties a full bar. Stealth still ends if the bar drops below 20. All other damage taken or dealt still ends Stealth at once.

1.1.0
---
- Now requires Player Abilities 1.2.0 or newer.
- Add Feller's Momentum, a two-level Woodcutting passive. Each log chopped with an axe adds a stack (up to 10), shown as pips under the crosshair, and each stack adds +0.03 to `realmsofreverie:axe_speed`. Stacks hold for 3/6 seconds after the last chop at levels 1/2, then fade one every 2 seconds. Felling Blow's logs grant no stacks. Without Realms of Reverie the meter still fills but nothing speeds up.
  - Speed per stack is in the server config; max stacks, hold and decay can be overridden per level with a `resource` block in the ability's datapack JSON.
- Add Stealth, the first class ability (Rogue, new "Class" category). A two-level passive: crouch out of combat to build a 100-point concealment bar under the crosshair, vanish once it reaches 20, and deal bonus damage with a melee hit from behind while hidden. The longer you stay hidden the higher the bar climbs and the harder the backstab hits. You also crouch-walk faster at all times.
  - Level 1: you vanish after 4 seconds of crouching at light level 10 or lower, and the bar gains 20 points every 4 seconds (full after 20 seconds). Monsters facing you within 5 blocks see you. +0.3 sneaking speed, +0.5 Stealth Backstab Damage (backstabs deal 1.5x when you have just vanished, up to 3x at a full bar).
  - Level 2: you vanish after 3 seconds at any light, and the bar gains 20 points every 3 seconds (full after 15 seconds). Monsters see you only within 1 block. +0.5 sneaking speed, +1.0 Stealth Backstab Damage (backstabs deal 2x when you have just vanished, up to 5x at a full bar).
  - Light above 10 at level 1 drains the bar 30 points a second and stops it building, the same as being seen, so stepping into bright light soon ends Stealth. Level 2 ignores light.
  - You hear a soft shimmer when you vanish and a fizzle when stealth breaks. Only you hear them.
  - New attribute `pa_reverie:stealth_backstab_damage`: backstabs deal 1 + its value times damage at 20 concealment, rising evenly to 1 + four times its value at a full bar, so gear or skill nodes can raise it.
  - Every 20 points above the first 20 add +0.05 sneaking speed while they last (up to +0.2 at a full bar).
  - While a monster sees you the bar drains 30 points a second instead of filling, and Stealth ends when it drops below 20. Break its line of sight and the bar builds again.
  - Standing up no longer ends Stealth: the bar drains 12 points a second while you stand or walk and 20 a second while you sprint, and Stealth ends when it drops below 20. Crouch again and it builds from where it is.
  - Dealing or taking damage, dying, or changing dimension ends Stealth and its effects at once. You can't fade again until 10 seconds after Stealth ends or your last fight.
  - While hidden in the dark (light 8 or lower) you get Shadow Sight: a night-vision glow with a blue fog that closes in as it gets darker (24/18/12 blocks at light 6–8/3–5/0–2, doubled at level 2). The fog also pulls back as the bar climbs, to twice those distances at a full bar. It eases in and out as you move between light and shadow.
  - Uses the Relics Vanishing effect for full invisibility when Relics is installed, and vanilla Invisibility otherwise.
- Add Shadow Step, a two-level Rogue class ability with no cooldown. Look at a spot within 20/40 blocks at levels 1/2 and step to it after a 1-second charge.
  - While charging, blue flames only you can see mark where you will land, and the mark follows your aim. Aiming somewhere you can't land cancels the step at no cost.
  - Needs and spends 70 Stealth concealment at both levels, so it only works after about 14 seconds of crouching at Stealth level 1 (about 10.5 at level 2), and a full bar buys one step. Stepping with less than 90 leaves you under 20 and ends Stealth. The cost can be changed with a `resource_cost` block in the ability's datapack JSON.
  - The landing spot must be at light 7 or lower with room to stand; a refused step costs nothing.
- Deepsight changes:
  - Fog pushed 8 blocks further at level 1 (16 to 24) and level 2 (28 to 36). Level 3 now has no fog at all.
  - Level 1 now lasts 4 minutes, down from 5 (1 minute less than its 5-minute cooldown), so level 2's 8 minutes is a real upgrade. Level 3 still lasts 15 minutes.
- Add Felling Blow, an instant Woodcutting ability. Stand within block-breaking reach of a living tree, look at it with an axe in hand and the whole tree comes down from the top in about a second. Every log is broken exactly as if you had chopped it by hand, and at level 3 the logs go straight to you. Each log costs axe durability and felling stops before the axe would break.
  - Needs and spends a full Feller's Momentum meter (10 stacks by default). The cost can be changed with a `resource_cost` block in the ability's datapack JSON.
  - Fells trees of up to 64/128/256 logs with a 90/60/40 second cooldown at levels 1/2/3. Larger trees are refused at no cost. Tree size and cooldown are in the server config.
  - Branches that only touch the tree diagonally are felled with it.
- Canopy Leap now finds the highest log of the tree you target, so bent trees such as acacia carry you to their real crown instead of being refused.
- Excavate no longer starts a Project MMO vein mine when the vein key is held.
- Feast of Life now reads food quality from QualityAPI instead of Quality Food. The bonus is still optional and scales with the food's quality tier level.
