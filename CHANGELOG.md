1.3.0
---
- Add Woodsman's Stride, a two-level Woodcutting passive. Each stack of Feller's Momentum adds 1%/2% movement speed at levels 1/2, up to 10%/20% at full, and full Momentum lets you step up whole blocks without jumping.
- Add Long Reach, a two-level Woodcutting passive. Each stack of Feller's Momentum adds 0.05/0.1 blocks of block reach at levels 1/2, up to 0.5/1 block at full.
- Both passives' numbers can be changed per level with `resource_attribute_grants` in their Player Abilities datapack config. Each entry needs `"resource": "pa_reverie:fellers_momentum"`, and the list replaces all of the passive's built-in grants. Toggling either off removes its bonus at once.
- Requires Player Abilities 1.6.0 or newer.