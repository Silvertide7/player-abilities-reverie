1.9.0
---
- Requires Player Abilities 1.16.0 or newer.
- Two new Grit attributes for skill tree nodes, both 0 by default:
  - `pa_reverie:grit_capacity`: how much more Grit the bar holds, on top of the 64 / 128 / 192 from its level. 16 makes a level 3 bar 208. If it drops, Grit above the smaller bar is lost.
  - `pa_reverie:grit_earn_bonus`: extra Grit from digging by hand and from survey bonuses. 0.05 is 5% more. It multiplies with Read the Soil, and leaves refunds as they are.
