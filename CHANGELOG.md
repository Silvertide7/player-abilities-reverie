1.7.0
---
- Requires Player Abilities 1.13.0 or newer.

### New mining abilities

- **Sounding** (`pa_reverie:sounding`, three levels). Aim at your own glinting ore with a pickaxe and use it: the glint is spent with a bell-like ring, and every ore of its kind within 8 / 12 / 16 blocks is outlined for you through stone, plus a chance for each one out to 12 / 18 / 24 blocks that falls to nothing at the edge. The outlines ripple out from the glint in 1 / 2 / 3 pulses, each lit for 2 seconds (`soundingPulsesLevel1`–`3`). Placed ore is never shown. Cooldown 120 s.
  - Node attributes, all 0 by default: `pa_reverie:sounding_certain_range`, `pa_reverie:sounding_outer_range` (blocks added to each range) and `pa_reverie:sounding_outer_chance` (added to the chance in the outer band).
- **Shatter** (`pa_reverie:shatter`, three levels). Aim at an ore with a pickaxe and charge it for a second: when the bar fills, the connected ore of that kind breaks with it, up to 4 / 8 / 16 ores, each as a real pickaxe break (Fortune, durability and tool tier apply). Letting go early spends nothing. Placed ore and stone are never broken, a pickaxe too weak for the ore is refused, and one shatter never breaks more than 64 ores. Shattering your own glint breaks twice as many ores, strikes the glint and gives back half the cooldown. One charge, cooldown 60 s.
  - Node attributes, all 0 by default: `pa_reverie:shatter_extra_ores`, `pa_reverie:shatter_extra_charges`, `pa_reverie:shatter_aftershock` (on your glint, each same-kind ore you broke while it was lit and each tier above 1 adds that many ores), `pa_reverie:shatter_splinter_chance` (chance per shattered ore to drop an extra copy, never of the ore block itself), `pa_reverie:shatter_fault_line` (the vein reaches across one block of stone) and `pa_reverie:shatter_to_inventory`.
- **Bore** (`pa_reverie:bore`, three levels). Tap it with a pickaxe in hand and for 6 / 8 / 10 seconds your pickaxe becomes a drill: whatever is up to three blocks in front of your eyes breaks as you walk and look around, in a spiral from the centre out, with mining cracks running ahead of it. Standing cuts a 3x3 tunnel that keeps a flat floor unless you look down; crouching cuts a 1 wide, 2 high hole in the direction you face, sloping with your view. Each block costs its hardness against a budget of 120 / 200 / 300 (stone 1, deepslate 2: about 13 / 22 / 33 blocks of 3x3 stone tunnel), and the drill stops when the budget, the time or your pickaxe runs out. Ore, blocks with contents, unbreakable blocks, blocks harder than 10, blocks your pickaxe can't harvest, budding amethyst, waterlogged blocks and blocks holding back water or lava are left standing. The pickaxe wears once every 5 ticks of digging. Charges 1 / 1 / 2, cooldown 180 s.
  - Node attributes, all 0 by default: `pa_reverie:bore_extra_budget`, `pa_reverie:bore_extra_seconds`, `pa_reverie:bore_extra_radius` (1 makes the tunnel 5 wide), `pa_reverie:bore_deepslate_specialization` (deepslate and tuff cost no more than stone), `pa_reverie:bore_rubble_sack` (blocks go to your inventory) and `pa_reverie:bore_strike_refund_seconds` (each glint strike takes that much off Bore's cooldown).
  - Bore's icon is temporary (it shares Excavate's).
- **Heart of the Vein** (`pa_reverie:heart_of_the_vein`, passive, three levels). Mining an ore of your glint's kind by hand within 4 / 5 / 6 blocks of it feeds the glint: each fed ore plays a rising chime (and at level 3 adds 1 second to its life), and every 3 / 2 / 2 fed ores charge it one tier, up to tier 3 / 4 / 5. At level 3, feeding a flare can reach the Fabled tier. Only real hand breaks count: not ability breaks, creative mode or placed ore.
  - Node attributes, all 0 by default: `pa_reverie:heart_of_the_vein_feed_radius` and `pa_reverie:heart_of_the_vein_seconds_per_fed_ore`.
- **Right-click shortcut:** with a pickaxe on your own glint, tap right-click to use Sounding and hold it to charge Shatter. While Shatter charges, the pickaxe draws back like a bow and swings when the vein breaks. Right-click anywhere else is unchanged, and the keybinds still work.
- **Felling Blow shortcut:** crouch and hold right-click on a log with an axe for half a second to fell the tree. Plain right-click still strips logs.

### Excavation: Grit and surveys

- **Grit** (`pa_reverie:grit`, passive, three levels) is the core of the new excavation tree. Digging a natural block in `#pa_reverie:grit_blocks` (dirt, sand, gravel, clay, mud, snow blocks, soul sand and similar) by hand with a shovel earns 0.25 Grit. The bar holds 64 / 128 / 192, never drains, and is kept through logout and death. Placed blocks, ability breaks and creative mode earn nothing. Nothing spends Grit yet; the excavation abilities that will are still to come.
- **Surveys:** with Grit, crouch and right-click with a shovel to tap two opposite corners of a dig, up to 128 / 256 / 512 blocks. After the first corner, crouch and scroll to set how far down it goes; the preview shows through the ground, with its size and your limit above the hotbar. Tapping one corner high and one low sets the height too. You can have one survey at a time: tap the same block twice to clear it before staking another. Plain right-click still makes paths.
  - The survey's border is outlined for you alone and is hidden by blocks in front of it. Block faces touching water or lava, in the survey or just outside it, show red, even through blocks.
  - When 5 or fewer blocks are left to dig, the number left shows above the hotbar. Tap a block to see it at any time.
  - Clearing every grit block pays 0.25 extra Grit for each one you dug by hand or that crumbled, if there were at least 16. The result shows with your other ability HUD elements. If there is no bonus, it says whether you dug too few or your Grit is full. A survey ends if you go more than 32 blocks from its nearest edge (you are warned at 24), or on death, logout or changing dimension.
  - **Faster digging:** from Grit level 2, your shovel pauses for only 4 ticks (3 at level 3) between blocks of earth in your own survey, instead of the usual 5. With an iron shovel on dirt that is about 13% / 29% more blocks a minute. Shovels that already break earth instantly gain nothing.
  - **Buried finds:** each natural block you dig by hand in a survey has a 0.25% chance to unearth something from the `pa_reverie:gameplay/survey_find` loot table: a pottery sherd, nuggets, candles, amethyst, lapis, an emerald or, rarely, a name tag. You only get your finds when you finish the survey; if it ends any other way, they are lost.
  - Node attributes, all 0 by default: `pa_reverie:grit_find_chance`, `pa_reverie:grit_find_rarity`, `pa_reverie:grit_loose_earth_chance`, `pa_reverie:grit_undermine` and `pa_reverie:grit_crumbling_finish`.
    - **Find chance** adds to the base chance: 0.0025 doubles it to 0.5%.
    - **Find rarity** makes sherds, emeralds and name tags likelier and nuggets and candles less so. It works as extra luck, so the luck you already have helps too.
    - **Loose Earth:** the chance for each block you dig by hand in a survey to loosen an exposed block nearby. It trickles and sparkles for 4 seconds; dig it in time and up to 12 connected blocks cave in.
    - **Undermine:** how many blocks directly above each one you dig by hand in a survey come down with it (up to 8). They count towards the 16 blocks a bonus needs, but do not add to the bonus.
    - **Crumbling Finish:** how many of a survey's last blocks crumble by themselves, once 16 have been dug: at most one for every 4 dug.
    - Crumbling blocks drop their items, wear your shovel and count towards the survey bonus, but earn no Grit or finds of their own. Placed blocks never cave in, and blocks holding back water or lava are left for you to dig. Crumbling stops before it breaks your shovel. All of this applies to Undermine too, apart from the bonus.
    - With Project MMO, blocks that crumble or are undermined give half the normal XP (`gritCrumbledBlockXpFraction`).
  - Crouching with a shovel no longer places an off-hand block; without crouching it still does.
- Placed sand, gravel and other falling blocks stay marked as placed after they fall.
- The Grit config section has the earn rate, survey bonus, size limits, how far you can go from a survey, the find chance, and Loose Earth's timing and size. Grit's icon is temporary (it shares Excavate's).

### Glint

- Glints now have tiers, 1 to 5, each with its own outline colour: white, light gold, gold, amber gold and red-amber gold. Most glints spawn at tier 1; each Glint level adds a small chance to spawn a tier higher, rolled again up to tier 3 (5% / 8% / 12%, plus the new `pa_reverie:glint_tier_chance` attribute). Higher tiers come from charging, which Heart of the Vein does.
- Striking a glint pays out by tier. Its drops are rolled as if your pickaxe had one more level of Fortune per tier, and you always get at least 2 of each drop, so a glinting iron ore gives at least 2 raw iron. A strike also drops 3 extra experience per tier and, with Project MMO, half the ore's base break XP again per tier. Before, a strike simply doubled the drops. A strike that drops only the ore block (Silk Touch, ancient debris) or nothing gives no bonus.
- Glints flash: the whole block lights up in its tier colour and fades back to the outline when the glint appears and each time it is charged, with a chime pitched higher each tier and a burst of sparkles. Higher tiers draw extra lines just inside the block's edges, one more per tier.
- New: **flares.** Sometimes a glint lights as a flare: for 2 seconds it counts two tiers higher and the whole block strobes, then it settles into an ordinary glint. Strike it in those 2 seconds for the bigger payout. Flares come only from the new `pa_reverie:glint_flare_chance` attribute, which is 0 unless a node grants it.
- New: the **Fabled tier**, tier 6. A flare charged while it flares can climb past tier 5 to tier 6 for the rest of the flare. The outline shimmers between deep red and bright gold, and reaching it rings out with a beacon sound.
- **Bonus rolls on big strikes.** A strike gets bonus rolls by the tier it pays at: 1 at tier 3, 1 at tier 4, 2 at tier 5, 3 at Fabled, plus 1 more when struck while flaring. Each roll picks one bonus by weight from those the strike's tier unlocks, so higher tiers can roll everything lower ones can, and a bonus can come up more than once:
  - Tier 3 and up: **experience bottles** (1–3 bottles o' enchanting) and **whetstone** (restores 10% of your pickaxe's durability).
  - Tier 4 and up: **PMMO surge** (another full share of the ore's PMMO XP; skipped without Project MMO) and **Miner's Rush** (Haste II for 15 s).
  - Tier 5 and up: **ore bloom** (up to 2 stone, deepslate or nether stone blocks within 2 blocks become the ore you struck, as natural ore) and **echo glint** (lights another ore of the vein at one tier lower).
  - Fabled only: **gem pocket**, a jackpot of 3–5 rolls on the `pa_reverie:gameplay/glint_gem_pocket` loot table (diamonds, emeralds, amethyst, lapis and gold by default).
  - Every bonus's weight, lowest tier and strength is in the Glint config; the blocks an ore bloom can replace are `#pa_reverie:ore_bloom_replaceable`. Addons can change the number of rolls with `GlintStrikeEvent.getBonusRolls()` / `setBonusRolls()`.
- Pity is available as an option: the new `pa_reverie:glint_pity_per_miss` attribute (0 by default) adds to the glint chance after each missed roll in a vein that had an ore to light, and resets when a glint lights.
- Level 3 glints seen through walls, and Sounding and Tremor Sense outlines, show only the sides of the block facing you, not its own back edges.
- Glints roll only when an ore is actually harvested: a claim mod cancelling the break, or a tool that can't harvest the ore, no longer rolls.
- Strike drops larger than a stack are split into full stacks.
- Leveling up Glint no longer clears your lit glints.
- Fixed level 3 glints showing through walls for only a moment before hiding behind stone again. Tremor Sense outlines had the same fault.
- New `/glint` debug command (permission level 2) on the block you are looking at: `/glint light [tier]`, `/glint flare [tier]`, `/glint charge` and `/glint clear`. Debug glints last 30 seconds and need Glint granted. `/glint flare 4` then `/glint charge` reaches Fabled.
- New config keys: `glintHigherTierChanceLevel1`–`3`, `glintStrikeExtraFortuneLevelsPerTier` (1), `glintStrikeMinimumCountPerDrop` (2), `glintStrikeExtraExperiencePerTier` (3), `glintStrikeExtraPmmoXpFractionPerTier` (0.5), `glintFlareTicks` (40) and `glintFlareTierBonus` (2). The `glintExtraCopiesPerStrike` key is removed; extra copies now come only from `pa_reverie:glint_yield`.

### Addon API

- Breaking: `GlintAbility.tryCreate` is now `tryCreate(player, pos, lifetimeTicks, source)`. The caller chooses how long the glint lasts and names the ability that made it. The `showsThroughWalls` argument is gone: every glint follows the player's Glint level.
- New ways to light a glint: `tryCreateFlare(...)`, `tryCreateAtTier(player, pos, lifetimeTicks, source, tier, asFlare)` and `tryLightNearestInVein(player, fromPos, oreKind, lifetimeTicks, source, tier)`, which lights the nearest lightable ore of a vein with the same pick Glint's own roll uses.
- New ways to work with lit glints: `end(player, pos)`, `addTicks(player, pos, ticks)`, `raiseTier(player, pos)`, `litGlints(player)` (position, block, source, tier, the tier a strike would pay now, ticks left, flare ticks left and same-kind ores broken while lit) and `lifetimeTicksOfRolledGlint(player)`.
- `GlintStrikeEvent` now carries the source, the tier paid (flare included), whether it was struck while flaring and whether it pays out, and the strike's drops (`getDrops()`, editable). It also takes flat extra experience and the PMMO XP share. It resolves at the highest priority, so drops other mods add at normal or high priority are kept and not copied. Its listeners run before the break's own roll for the next glint, so a listener can take the freed slot. `getOtherLitOres()` is removed; use `GlintAbility.litOrePositions(player)`.
- New events on the game bus: `GlintLitEvent` (tier, source, lifetime, whether it's a flare), `GlintChargedEvent` (new tier, and the tier a strike would pay right after), `GlintFlareFadedEvent` and `GlintEndedEvent` (tier, same-kind ores broken while lit, and a reason: expired, ore lost, ended by an ability, player died, left the dimension, player left, or Glint deactivated). `GlintEndedEvent` is also posted on logout and on returning from the End.
- `GlintAbility.SOURCE_OF_ROLLED_GLINTS` (`pa_reverie:glint`) and `GlintAbility.FABLED_TIER`.
- Network protocol version is now 2.

### Other changes and fixes

- Bore and Excavate break blocks exactly like mining by hand: other mods' drop changes apply, infested stone releases silverfish, mining stats count and protected blocks stay protected. Excavate's durability cost is unchanged (none).
- Fixed: Caisson cancelled itself a moment after it started and set its full cooldown. It now builds the whole bubble, only dries still water so collapsing no longer turns flowing water into source blocks, and pistons can no longer break the bubble to drain water.
- Fixed: a server crash when a level 3 Peaceful Reverie caster drank milk, used a totem or had their effects cleared.
- Fixed: moving out of Peaceful Reverie no longer leaves you invisible, and Restful Meditation ends cleanly when you move.
- Fixed: Feast of Life's absorption now actually applies; food effects keep their normal chances; spectators and expired conjured food are ignored.
- Fixed: placing and breaking logs no longer shortens Canopy Leap's cooldown (it now needs an axe and a natural log), and placed logs touching a tree are no longer felled or split.
- Fixed: Tremor Sense finds ore right next to you and scans from where you started the cast; Woodsong also finds trees close by.
- Fixed: Hunter's Mark no longer reveals spectators, and Bountiful Cut never rolls on Felling Blow logs.
- Performance: several abilities no longer re-scan the world every tick while charging, and pistons are much cheaper around placed blocks.
