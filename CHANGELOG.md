# Changelog

All notable changes to **LPExtras** are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project
adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.4.0] - 2026-12-06

The first public, fully-documented release of LPExtras.

### Added

- **Visual mobs selection system** — search by name or ID, full category separation and complete
  pagination. All mobs in a category (and the search) are accessible, and selection works from any
  page or category.
- **Selection self-test** — `elp debug selftest` now verifies the mob selection flow (categories,
  search, pagination coverage, selection by id).
- **Unit tests (JUnit 5)** — cover the pure logic (`Durations`, `Text`, gradients, movements,
  `MobSpec` parsing) and run in CI via `mvn verify`, alongside the runtime self-tests.
- **Complete documentation** — English Wiki covering getting started, features, configuration,
  commands, developers and troubleshooting, alongside the Portuguese guides.
- **Repository tooling** — issue templates, pull request template, contributing guide, code of
  conduct, security policy, support guide and agent instructions.
- **GitHub Actions** — automated build, compatibility check and release workflows.

### Fixed

- **Mob selection menu** — the picker mutated a single already-shown panel instead of rebuilding it,
  so the search never applied, only the first page was shown, categories were ignored and
  navigation did not refresh the list. `MobMenus.openPick` now keeps the state (category, query,
  page) and rebuilds + re-shows the panel on every change.
- **Mob visibility option was inert** — `MobSpec.Visibility` was configurable in the editor but the
  renderer ignored it. `MobRender.canSee` now applies the rule (server default / others / self /
  permission) per viewer in `Rig.setVisible`.
- **Mob permissions not enforced** — `lpextras.mobs` now gates the mob catalog/editor, and
  `lpextras.mobs.see` gates the `PERMISSION` visibility mode.
- **Self-test could report false success** — `MobTest` failures were not propagated to `SelfTest`
  (the final result counted the mob stage as passed regardless). `MobTest.run` now returns the
  failure count and `SelfTest` aggregates it; the final result is `AUTOTESTE OK` only when every
  stage passes.
- **Debug mode** — `/elp debug` now reports the mob system state (availability, packets sent,
  permissions) and the per-player diagnostic shows the mob count and visibility rules.
- **Code cleanup** — removed dead code (`MobVariants.isColorable`, unused `Colorable` import),
  a redundant branch in `LPService.trace`, a confusing unit mix in `TagStyle.phase`, and a
  redundant computation in `MobVariants.periodicEvent`.
- **Documentation** — corrected the preset count (24 bundled, not 12), removed references to
  non-existent packs/files, fixed the `material`/`text` example, and removed the obsolete
  `LPExtras-docs.zip` archive.

### Changed

- Project version bumped to **1.4.0**.
- Repository reorganized for a professional, contribution-ready presentation.
- EgoCraft branding removed from current plugin defaults (Gradient Studio default name, the
  `supremo` visual profile and the `rank_supremo`/`rank_plus` presets).
- CI (`build.yml` and `release.yml`) now runs **`mvn -B verify`** so unit tests run on every
  build and release, not just compilation.

### Notes (technical transparency)

- **Two deprecation warnings are intentionally kept** (no equivalent API preserves the feature):
  `Plugin.getDescription()` (the only way to read another plugin's declared permissions) and
  `Entity.setVisualFire(boolean)` (removing it would break the Blaze visual-fire effect). They
  are not bugs; see `docs/14-testes.md`.
- **Self-test via RCON:** the final summary lines of `/elp debug selftest` (`✔ 2D/3D`, `✔ Motor`,
  `AUTOTESTE OK/COM FALHAS`) are sent by a delayed task and the Paper RCON client does not relay
  asynchronous messages after the command returns, so they are not shown in the direct RCON
  response. This is a **known limitation of RCON**, not a self-test failure — every block reports
  `ok`, none reports `fail`, and the result is confirmed by the 34 unit tests and `mvn clean
  verify`.

## [1.3.0]

### Added

- **Visual mobs** — virtual Vanilla entities spawned via NMS packets (no AI, no collision, no client
  mods). Catalog of 82 (1.21.1) / 90 (26.3) mobs across 5 categories, with behavior, orientation,
  visibility, variants and native animation.
- **Native Paper Dialogs** — `/elp` panel uses native Dialogs with automatic chest-menu fallback.
- **Mob editor and self-test** — `/elp` mob editor plus `elp debug selftest` mob diagnostics.

### Fixed

- **Invisible mobs after save** — `MobRender` now applies the computed target position on spawn and
  every tick (`applyTransform`), so mobs no longer render at the world origin.

## [1.1.1]

### Fixed

- **Tag flicker/jump glitch** — each position packet caused a visible "hop" (~0.55 block). The tag is
  now fully interpolated on 1.21.1 and 26.3 (0 visible jumps).

## [1.1.0]

### Added

- **Rigid follow** — tags and effects are mounted on the player client-side like a vanilla nametag,
  with no delay, sway or oscillation, even flying or running.
- **Animated TAB list and chat** — the same animation on the same clock as the head tag.

### Changed

- **Particle system removed** — all effects now use native display entities (Item/Block/Text
  Display), no longer dependent on the client's "Particles" option. Old configs migrate
  automatically (`SNOWFALL` → `❄` + `FALL`), with backups.

## [1.0.0]

### Added

- **Animated group tags** from LuckPerms — above the head, in chat and in the TAB list.
- **9 animated gradient modes** — horizontal, vertical, diagonal, pulsing, reverse, cyclic, stepped,
  glow and static.
- **Display-entity effects** — items, miniature blocks and symbols.
- **13 movement types** — static, horizontal, vertical, orbital, pulsing, rotation, float, sweep,
  bounce, circular, fade, spiral, fall.
- **`/elp` panel** with full LuckPerms management: groups, players, inheritances, permissions,
  contexts.
- **Permission inspector** — origin, conflicts, duplicates, denials.
- **Ready-made presets** with export and import.
- **Performance engine** — shared frame cache, animates only what is watched, pauses with no
  observers.
- **Particle effects** (removed in 1.1.0).
- **Paper 1.21 → 26.3** compatibility with a single jar.

[1.4.0]: https://github.com/salkile/LPExtras/releases/tag/v1.4.0
[1.3.0]: https://github.com/salkile/LPExtras/releases/tag/v1.3.0
[1.1.1]: https://github.com/salkile/LPExtras/releases/tag/v1.1.1
[1.1.0]: https://github.com/salkile/LPExtras/releases/tag/v1.1.0
[1.0.0]: https://github.com/salkile/LPExtras/releases/tag/v1.0.0
