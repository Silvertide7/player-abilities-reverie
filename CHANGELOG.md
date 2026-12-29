1.8.0
---
- Requires Player Abilities 1.15.0 or newer.
- **Breaking:** Escape Shaft (`pa_reverie:escape_shaft`) is removed; Burrow replaces it. Players who had it lose it, and packs should drop it from their skill trees.
- These abilities are now off in adventure mode: Burrow, Canopy Leap, Caisson, Verdant Cascade, Rain Dance, Hunter's Mark, Bore, Shatter, Timber, Excavate, Backfill and Groundsense. A datapack can turn any of them back on with `"disabled_in_adventure_mode": false`. A Burrow already underway carries you up and out.
- With Structure Shield installed, those abilities are also off in survival inside its protected structures, unless a datapack sets `"disabled_in_protected_structures": false`. Burrow can't tunnel into one from outside, Canopy Leap can't land in one, and Caisson leaves its water alone.

### Excavation: Grit and surveys

- **Grit** (`pa_reverie:grit`, passive, three levels) is the core of the new excavation tree. Digging a natural block in `#pa_reverie:grit_blocks` (dirt, sand, gravel, clay, mud, snow blocks, soul sand and similar) by hand with a shovel earns 0.25 Grit. The bar holds 64 / 128 / 192, never drains, and is kept through logout and death. Placed blocks, ability breaks and creative mode earn nothing. Excavate, Backfill, Burrow and Groundsense spend it.
- **Surveys:** with Grit, crouch and right-click with a shovel to tap two opposite corners of a dig, up to 128 / 256 / 512 blocks. After the first corner, crouch and scroll to set how far down it goes; the preview shows through the ground, with its size and your limit above the hotbar. Tapping one corner high and one low sets the height too. You can have one survey at a time: tap the same block twice to clear it before staking another. Plain right-click still makes paths.
  - The survey's border is outlined in violet for you alone and is hidden by blocks in front of it. Block faces touching water or lava, in the survey or just outside it, show red within 8 blocks of you, even through blocks.
  - When 5 or fewer blocks are left to dig, the number left shows above the hotbar. Tap a block to see it at any time.
  - Clearing every grit block pays 0.25 extra Grit for each one you dug by hand or that crumbled, if there were at least 16. The result shows with your other ability HUD elements. If there is no bonus, it says why: too few blocks cleared, none dug by hand, or your Grit is full. A survey ends if you go more than 32 blocks from its nearest edge (you are warned at 24), or on death, logout or changing dimension.
  - **Faster digging:** from Grit level 2, your shovel pauses for only 4 ticks (3 at level 3) between blocks of earth in your own survey, instead of the usual 5. With an iron shovel on dirt that is about 13% / 29% more blocks a minute. Shovels that already break earth instantly gain nothing.
  - **Buried finds:** each natural block you dig by hand in a survey has a 0.2% chance to unearth something from the `pa_reverie:gameplay/survey_find` loot table: nuggets, raw metal, amethyst, lapis, an emerald or, rarely, a name tag. You only get your finds when you finish the survey; if it ends any other way, they are lost. A survey needs at least 24 natural blocks when you stake it to hold finds (`gritSurveyFewestBlocksForFinds`), and the staking message says when it has too few.
  - **Jackpots:** once a survey holds one find, each later find in it has a 5% chance to also hit a jackpot (`gritSurveyJackpotChance`). Finish the survey to claim it: a big haul from its own `pa_reverie:gameplay/survey_jackpot` loot table, listed in chat. Like your finds, it is lost if the survey ends any other way.
  - Node attributes, all 0 by default: `pa_reverie:grit_find_chance`, `pa_reverie:grit_find_rarity`, `pa_reverie:grit_loose_earth_chance`, `pa_reverie:grit_undermine`, `pa_reverie:grit_crumbling_finish` and `pa_reverie:grit_read_the_soil`.
    - **Find chance** adds to the base chance: 0.002 doubles it to 0.4%.
    - **Find rarity** makes emeralds, raw gold and name tags likelier and nuggets less so. It improves jackpots the same way. It works as extra luck, so the luck you already have helps too.
    - **Loose Earth:** the chance for each block you dig by hand in a survey to loosen an exposed block nearby. It trickles and sparkles for 4 seconds; dig it in time and up to 12 connected blocks cave in.
    - **Undermine:** the chance for each block you dig by hand in a survey to bring down the one directly above it: 0.35 is 35%. Above 1, it always brings down that many and has a chance at one more: 1.35 is one block, and 35% of the time two (up to 8). They count towards the 16 blocks a bonus needs, but do not add to the bonus.
    - **Crumbling Finish:** the last share of a survey that crumbles by itself, once 16 blocks have been dug by hand: 0.1 is the last tenth, and 0.25 is the most.
    - **Read the Soil** (`grit_read_the_soil`, 1 is normal strength): staking a survey tells you its most common natural soil, and each block of that soil you dig by hand in it gets a perk. Clay and mud earn double Grit; gravel adds 0.1% find chance; sand, soul sand and snow have a 35% chance to bring down the block above, added to Undermine; dirt adds 3% to the chance of loose earth, even without the Loose Earth node. Packs can sort blocks into `#pa_reverie:soil_clay`, `soil_gravel`, `soil_sand` and `soil_dirt`.
    - Crumbling blocks drop their items, wear your shovel and count towards the survey bonus, but earn no Grit or finds of their own. Placed blocks never cave in, and blocks holding back water or lava are left for you to dig. Crumbling stops before it breaks your shovel. All of this applies to Undermine too, apart from the bonus.
    - With Project MMO, blocks that crumble or are undermined give half the normal XP (`gritCrumbledBlockXpFraction`).
  - Crouching with a shovel no longer places an off-hand block; without crouching it still does.
- Breaking: **Excavate** (`pa_reverie:excavate`) now needs a shovel in hand and spends Grit: 0.5 / 0.45 / 0.375 for each block it digs, so a full bar clears a full-size survey when Excavate is the same level as Grit, stopping when you run out or put the shovel away. With a survey staked, it digs out the survey from the top down; without one, it digs the same box in front of you as before. Its cooldown is 20 / 15 / 10 s instead of 480 / 360 / 240 s. The cost shows as you charge it.
  - Blocks it digs in a survey count as cleared but add nothing to the completion bonus. It never breaks suspicious sand and gravel, and leaves blocks that hold back water or lava, including sand that would fall and let it in.
  - Node attributes, all 0 by default:
    - `pa_reverie:excavate_clean_sweep` (a dig that clears the last of your survey gives back this share of the Grit it spent, unless loose ground falling in from above leaves something to dig).
    - `pa_reverie:excavate_keen_spade` (natural blocks it digs in a survey can unearth buried finds, at this share of the chance digging by hand has).
    - `pa_reverie:excavate_boulder_breaker` (at 1, it also breaks natural stone in your survey, `#pa_reverie:excavate_boulders`, for double the Grit. A shovel gets no drops from it. Never ores, placed blocks or anything that holds contents, but stone placed before this version counts as natural).
  - Clearing the survey, or going too far from it, stops the dig. Blocks it is not allowed to break cost nothing.
  - With Project MMO, blocks it digs give the same half XP as crumbled blocks (`gritCrumbledBlockXpFraction`). The Grit cost is `excavateGritPerBlock`.
- **Backfill** (`pa_reverie:backfill`, three levels) puts earth back. It spends 0.25 / 0.2 / 0.15 Grit (each use rounds up to a whole Grit) and one block of carried earth (`#pa_reverie:grit_blocks`) for each block it places, and builds as much as you can pay for. It places 30 blocks a second, one after another. With it selected, an outline shows what it will build.
  - Look into your survey from outside it, up to 16 blocks away with nothing in between, to fill its empty space from the bottom up. Water and lava in it are pushed out. It comes back once for space a mob or player was standing in. This also works on the last survey you finished, until you start another or go more than 32 blocks away, which also stops a fill underway.
  - Otherwise it builds where you look: a bridge ahead or stairs up or down (3 wide, 6 / 9 / 12 long), or a pillar (4 / 6 / 8 high) that lifts you when you look nearly straight up or down. Bridges and stairs stop at solid ground, so step up to an edge to build down from it. These never use sand or gravel.
  - Crouch and use it on something it just built, within 30 seconds, to take that build back with its blocks and Grit.
  - It uses the earth in your off hand first, then whichever you carry most of. It never replaces solid blocks or deep snow, buries mobs or players, builds where you may not, or places sand or gravel where it would fall. You can't build with it while riding, and a new build waits for the last one to finish, except a Soft Landing pad. With Project MMO, it gives no placing XP. The Grit cost is `backfillGritPerBlock`.
  - Node attributes, all 0 by default:
    - `pa_reverie:backfill_causeway` (seconds: a bridge you just built keeps growing three blocks ahead of you, whichever way you turn, while you walk on it. Sneaking stops it).
    - `pa_reverie:backfill_soft_landing` (at 1, using it while falling more than 3 blocks puts a 3x3 pad below you, and landing on what you last built does not hurt).
    - `pa_reverie:backfill_restoration` (filling a survey, or the last one you finished, gives back this share of the Grit it spent, so 0.5 is half, and turns dirt under open sky to grass, unless you run out of earth or Grit first or the fill is cut short).
- **Burrow** (`pa_reverie:burrow`, three levels) lets you swim through the ground like a mole. You hop up, dive in and keep moving at 6 / 7 / 8 blocks a second, curving toward wherever you look. There is no key to hold.
  - Level 1 goes through natural earth (`#pa_reverie:grit_blocks`), level 2 also through stone (`#pa_reverie:burrow_stone`) and level 3 also through deepslate (`#pa_reverie:burrow_deepslate`). Ores in the ground count as the rock around them. Nether forest floors, moss, sculk, magma and packed ice count as stone.
  - Break the surface and you burst out in a shower of clods. The longer you were under, up to 2 seconds, the harder you launch, and landing from your own launch does not hurt. The clods vanish when they land.
  - Use it again or sneak to stop where you are, in a two-block pocket that is really dug around you. The same happens when your Grit runs out. A pocket is never dug through placed blocks, ores, farmland, infested stone (packs can add to `#pa_reverie:burrow_pocket_spares`), chests or anything else that holds contents, under things like torches and doors that would break, next to lava, under loose sand or gravel, or where you would fall into a cave. There you rise until one can be dug. Pockets avoid water too, unless there is no other way to stop. You return to where you went in only if nothing else works.
  - It spends 6 Grit a second in earth, 10 in stone and 14 in deepslate (`burrowGritPerSecond`, `burrowGritPerSecondInStone`, `burrowGritPerSecondInDeepslate`), with a warning near the end. Levels 2 and 3 take 15% and 30% off. The 10 / 8 / 6 s cooldown starts when you come out, or 2 s if you never got under. It can't be used while swimming, gliding or flying.
  - Apart from the pocket where you stop, nothing is really dug: only you see the lit tunnel around you, and the ground is whole behind you. Others hear digging and see crumbs where you pass just below the surface.
  - Water, lava, ground your level does not reach, blocks you may not touch, and earth, stone or deepslate that someone else placed stop you. You can go through what you placed yourself, but stopping never digs it out. Earth placed before this version counts as someone else's; stone and deepslate placed before it count as natural.
  - Node attributes, all 0 by default:
    - `pa_reverie:burrow_porpoise` (at 1, bursting out no longer ends it: you arc over and dive back in, as often as you like, until you stop, land on something else or run out of Grit).
    - `pa_reverie:burrow_momentum` (holding a line for 3 seconds builds up to this much extra speed, so 0.5 is 50% faster; turning loses it bit by bit, and hitting a wall loses it all).
    - `pa_reverie:burrow_clean_entry` (with Porpoise, diving back in while looking steeply down keeps your momentum and refunds this much Grit, never more than half of what the last dive cost).
    - `pa_reverie:burrow_nose_for_finds` (range in blocks: notes only you hear come from the nearest suspicious sand or gravel, faster and higher as you close in). Packs can add blocks to `#pa_reverie:archaeology_finds`.
    - `pa_reverie:burrow_mole_run` (each column of your survey you pass under or through loosens it for this many seconds, up to 30. Once you come out, your shovel hardly pauses between blocks there and each block you dig brings down the one above it).
    - `pa_reverie:burrow_earth_efficiency` (share of the Grit cost saved in earth, so 0.25 is 25% less).
    - `pa_reverie:burrow_stone_efficiency` (the same for stone and deepslate).
    - `pa_reverie:burrow_deepslate` (at 1, opens deepslate before level 3).
- **Groundsense** (`pa_reverie:groundsense`, three levels) feels for hollow ground. It spends 20 / 16 / 12 Grit (`groundsenseGritLevel1` to `3`) and outlines the walls of caves, tunnels and rooms within 12 / 18 / 24 blocks, through the earth and for you alone, for 10 seconds. Cooldown 60 / 50 / 40 s.
  - The cave you stand in is drawn fainter than separate ones. Text above the hotbar says how many separate hollows are in range and how to reach the nearest, such as "9 down, 4 east". A cave that winds out of range and back counts more than once.
  - **On your own survey** (standing on or in it), it reads only the survey and 3 blocks around it, for half the Grit: outlines of any hollow ground there, and text saying whether there is any. Lava and creatures stay hidden without their nodes.
  - Walls you can already see are not outlined, and neither are open air, water or gaps smaller than 8 blocks. If there is nothing to find, it says so. In the End it does not look for rooms, because the void would count as one.
  - With Structure Shield installed, nothing inside its protected structures is shown. Hunter's Mark skips creatures inside them too.
  - Node attributes, all 0 by default:
    - `pa_reverie:groundsense_lava` (at 1, also outlines lava in orange).
    - `pa_reverie:groundsense_echo` (the first time you dig by hand or burst out of a Burrow into a separate hollow you sensed, this share of the Grit you spent comes back, once per use).
    - `pa_reverie:groundsense_tremor` (at 1, creatures moving in separate hollows glow while the outlines last, and the text counts the ones in there).
  - It also outlines suspicious sand and gravel, and the text says how many there are. Packs can add blocks, such as chests, to `#pa_reverie:archaeology_finds`, which Burrow's Nose for Finds uses too.
- Placed sand, gravel and other falling blocks stay marked as placed after they fall.
- The Grit config section has the earn rate, survey bonus, size limits, how far you can go from a survey, the find chance, and Loose Earth's timing and size.

### Glint

- **Bonus rolls on big strikes.** A strike gets bonus rolls by the tier it pays at: 1 at tier 3, 1 at tier 4, 2 at tier 5, 3 at Fabled, plus 1 more when struck while flaring. Each roll picks one bonus by weight from those the strike's tier unlocks, so higher tiers can roll everything lower ones can, and a bonus can come up more than once:
  - Tier 3 and up: **experience bottles** (1–3 bottles o' enchanting) and **whetstone** (restores 10% of your pickaxe's durability).
  - Tier 4 and up: **PMMO surge** (another full share of the ore's PMMO XP; skipped without Project MMO) and **Miner's Rush** (Haste II for 15 s).
  - Tier 5 and up: **ore bloom** (up to 2 stone, deepslate or nether stone blocks within 2 blocks become the ore you struck, as natural ore) and **echo glint** (lights another ore of the vein at one tier lower).
  - Fabled only: **gem pocket**, a jackpot of 3–5 rolls on the `pa_reverie:gameplay/glint_gem_pocket` loot table (diamonds, emeralds, amethyst, lapis and gold by default).
  - Every bonus's weight, lowest tier and strength is in the Glint config; the blocks an ore bloom can replace are `#pa_reverie:ore_bloom_replaceable`. Addons can change the number of rolls with `GlintStrikeEvent.getBonusRolls()` / `setBonusRolls()`.

### Addon API

- Breaking: `tryLightNearestInVein(...)` takes the glint's tier as a new last argument. Pass 1 for the old behaviour.

### Other changes and fixes

- **Felling Blow shortcut:** crouch and hold right-click on a log with an axe for half a second to fell the tree. Plain right-click still strips logs.
- Fixed: cancelling Mend now uses the `cooldown_ticks` set in a datapack, if there is one.
- Fixed: Shatter's cooldown refund for breaking your own glint is now worked out from the `cooldown_ticks` set in a datapack, if there is one.
- Fixed: Bore could let water or lava in from beside sand or gravel stacked above the block it dug.
