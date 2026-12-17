# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.1.0] - 2026-12-17

### Added
- **Runtime Iris integration (no more shaderpack patching)**: when Iris loads a shaderpack, the mod now injects
  its lamp → colored-light material mappings directly into Iris' in-memory `IdMap` and enables the pack's
  colored blocklight switch (e.g. `MULTICOLORED_BLOCKLIGHT`) through Iris' option queue.
  - Works with **BSL Shaders v10.1.x (recommended)** and **BSL Shaders Classic v10.0** out of the box —
    any pack using the BSL "Colored Light Data" convention (`block.15xxx` entries + `lightColorsRGB` table +
    `MULTICOLORED_BLOCKLIGHT` macro) is detected automatically.
  - Entries are **appended** to existing material-ID lists (merging with the pack's own vanilla colored-light
    mappings instead of overwriting them, which the old patch script accidentally did for 6 BSL IDs).
  - Graceful fallback: packs without colored blocklight support (Complementary Reimagined/Unbound,
    Rethinking Voxels, Photon, Bliss, Just Colored Lighting, Solas, miniature-shader, …) and vanilla/no-shader
    setups simply keep the lamps' normal white light; a single log line is written and nothing crashes.
  - Optional, zero hard dependency: client Mixin config is gated by `WorklightMixinPlugin` (only applies when
    Iris is installed).
  - New config `config/worklight-iris.json` (`enabled`, `enableColoredLightDefine`, `debug`, `dyeOverrides`).
  - Logs are tagged `[Worklight/Iris]` (detected convention, injected entry count, fallback reason).
- Optional dependency declaration on `iris` in `neoforge.mods.toml`.

### Changed
- Colored light no longer requires modifying shaderpack `.zip` files or keeping `.bak` backups; shaderpack
  updates and switching packs work without re-patching.
- README: documented that colored light requires a supporting shaderpack, listed recommended / unsupported
  packs, the fallback mechanism, the new config file and the `[Worklight/Iris]` log tag.

### Removed
- `patch_worklights_shaders.ps1` (obsolete shaderpack patching script). If an old patched shaderpack is still
  present, restore the original from its `.zip.bak`; the mod detects already-patched packs and skips injection.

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
