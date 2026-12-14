# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.0.0] - 2026-12-15

### Added
- Four lamp blocks: **Panel Light**, **Tube Light**, **Can Light**, **Spot Light**
  (thin shells with separate metal frame + glowing lens, `cutout` round models for can/spot).
- 16-color dye tinting (lens only; frame/metal stay metal) via right-click with a dye.
- Waterlogged support for all lamps (works in water / pools).
- Five modes per lamp, switched with the **Worklights Wrench**:
  - Always On — lit when there is **no** redstone signal
  - Always Off — lit when there **is** a redstone signal
  - RGB1 Rainbow Flow — tube only, hue driven by world position so adjacent tubes line up
  - RGB2 Color Cycle — tube only, hue cycling + breathing
  - RGB3 Color Breathe — tube only, dye-colored breathing
- Wrench actions: **sneak + right-click** cycles the selected action; **right-click** applies it
  to a lamp; **rotate** (tube only) turns the tube 90° in its mounting plane
  (ceiling/floor: X↔Z axis, wall: horizontal↔vertical).
- Mining rules: hardness 3.5, cannot be mined bare-handed, any tool (sword/axe/pickaxe/shovel/hoe/wrench/modded tools) works; the wrench breaks lamps instantly.
- Items: **Fluorescein** (dye crafting material) and **Worklights Wrench**.
- Recipes: fluorescein (4 dyes + redstone), four lamps (iron nuggets + glass panes + fluorescein), wrench.
- Tags: `worklight:wrenches`, `worklight:breaking_tools`, `c:tools/wrench`, `c:tools`.
- Optional BSL shader integration: colored block light entries (see README, patch script in `dist/`).

### Notes
- `color` block state encodes lit state (0–15 = lit, 16–31 = off) so Iris colored-light entries match only lit lamps.
- RGB animations are client-side rendering only; light color stays white for RGB1/RGB2, dye-colored for RGB3.
