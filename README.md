<div align="center">

<img src="assets/logo.png" alt="LPExtras logo" width="220"/>

# LPExtras

**A visual and administrative extension for LuckPerms on Paper servers.**

Animated group tags, continuous gradients, display-entity effects, visual mobs and a native
admin panel — **no resource pack, no client-side mods.**

**Paper 1.21 → 26.3 · one jar · LuckPerms**

</div>

<div align="center">

![Version](https://img.shields.io/badge/version-1.4.0-7F5AF0?logo=maven&logoColor=white)
![Platform](https://img.shields.io/badge/platform-Paper-2CB67D?logo=papermc&logoColor=white)
![Java](https://img.shields.io/badge/Java-21%2B-ED8B00?logo=openjdk&logoColor=white)
![LuckPerms](https://img.shields.io/badge/LuckPerms-required-7F5AF0?logo=luckperms&logoColor=white)
![License](https://img.shields.io/badge/license-MIT-blue)
![Status](https://img.shields.io/badge/status-active%20development-brightgreen)

[Documentation](#documentation) · [Installation](#installation) · [Releases](https://github.com/salkile/LPExtras/releases) · [Support](#support-and-community)

</div>

---

## About LPExtras

LPExtras is a **visual and administrative extension for [LuckPerms](https://luckperms.net/)** that
runs on **Paper** servers. It takes the groups, permissions and prefixes you already manage in
LuckPerms and turns them into **animated, synchronized visuals** — tags above the head, in chat and
in the TAB list — without a resource pack and without any client-side mod.

> **LPExtras does not replace LuckPerms.** Every group, permission, inheritance, prefix and weight
> operation is performed through the official LuckPerms API. There is no "second permission system."
> If you remove LPExtras, your LuckPerms data remains exactly as it was.

Everything is rendered through **server-side packets** using Paper's native APIs (display entities,
native Dialogs, scoreboard teams) and a reflection-based version bridge, so a **single jar** works
from **Paper 1.21 through 26.3**.

**Developed by [tybakk (salkile)](https://github.com/salkile).**

---

## Features

- **Animated group tags** — tags above the head, in chat and in the TAB list, all running the
  **same animation** on the **same clock**, so the three stay perfectly synchronized.
- **Rigid follow** — tags and effects are mounted on the player client-side like a vanilla nametag:
  no delay, sway or oscillation, even while flying or running.
- **Continuous animated gradients** — 9 modes (horizontal, vertical, diagonal, pulsing, reverse,
  cyclic, stepped, glow and static) with any number of colors and a continuous cycle.
- **Display-entity effects** — real items, miniature blocks and symbols (★ ✦ ❄ $ ⚡) rendered as
  native display entities attached to the player.
- **13 movement types** — static, horizontal, vertical, orbital, pulsing, rotation, float, sweep,
  bounce, circular, fade, spiral and fall. **Register your own through the API.**
- **Visual mobs** — virtual **Vanilla** entities (cows, creepers, axolotes, the Ender Dragon…)
  spawned via NMS packets: **no AI, no collision, no client mods.** Catalog of **82 (1.21.1) /
  90 (26.3)** mobs across 5 categories, with behavior, orientation, visibility, variants
  (baby / breed / colors) and its own animation.
- **`/elp` panel** — native Paper Dialogs (forms with fields, sliders, selections) with an
  **automatic fallback to chest menus** on versions without the Dialog API.
- **Full LuckPerms management** — groups, players, inheritances, permissions, contexts.
- **Permission inspector** — where each permission comes from, conflicts, duplicates, denials.
- **Ready-made presets** — 24 bundled presets (visual themes, member, staff and rank styles), with export and import.
- **Performance engine** — a single shared frame clock, animates only what someone is watching,
  and pauses when there are no observers.
- **Compatibility** — TAB (NEZNAMY), PlaceholderAPI and third-party chat plugins.
- **Paper 1.21 → 26.3** with a **single jar** (reflection-based version bridge).

---

## Visual showcase

LPExtras renders everything server-side through packets. Below are the areas users typically
demonstrate. **Placeholders are reserved for real screenshots/GIFs** — capture them on your own
server to show your exact setup.

> Capture these on your server and drop the images into `assets/screenshots/` to complete the
> showcase. Each slot maps to a documented feature.

| Feature | Screenshot slot | Notes |
|---|---|---|
| Animated tags | `assets/screenshots/animated-tags.png` | Tag above the head with a running gradient |
| Gradients | `assets/screenshots/gradients.png` | The 9 gradient modes in action |
| Visual effects | `assets/screenshots/effects.png` | Items, blocks and symbols attached to the tag |
| Visual mobs | `assets/screenshots/mobs.png` | A visual mob next to the tag |
| Admin panel | `assets/screenshots/panel.png` | The `/elp` panel |
| Group management | `assets/screenshots/groups.png` | LuckPerms group editor |
| Permission inspector | `assets/screenshots/inspector.png` | Permission trace / conflicts |
| Presets | `assets/screenshots/presets.png` | Preset picker and preview |

> No placeholder or fabricated screenshots are included. Add real captures to fill the showcase.

---

## Installation

1. Place **LuckPerms** and **`LPExtras-1.4.0.jar`** into your server's `plugins/` folder.
2. Restart the server (do **not** use `/reload` on a first install).
3. In-game, OP yourself and open **`/elp`**.

### Quick start (5 minutes)

1. Open **`/elp` → Visual** → pick a group → **★ Apply preset** → choose **Sword Sweep**.
2. Click **◉ Preview** — the animated tag appears in front of you for 15 seconds.
3. Done: every player in that group now has the animated tag above the head, in chat and in the
   TAB list.

To verify everything is working, run from the console:

```bash
elp debug selftest
```

---

## Requirements & compatibility

| Requirement | Notes |
|---|---|
| **Paper** | 1.21 → 26.3 (single jar) |
| **LuckPerms** | Required dependency |
| **Java 21+** | Paper ≥ 26.1 requires **Java 25** |
| **PlaceholderAPI** | Optional — enables `%lpextras_*%` placeholders |
| **TAB** | Optional — TAB list and nametag integration |

### Version bridge

The NMS packet layer is **per-version**, resolved by reflection at startup with automatic fallbacks:

- **`EntityPositionSyncPacket`** (`ClientboundEntityPositionSyncPacket.of`) on **1.21.2+**.
- **`TeleportEntityPacket`** (`ClientboundTeleportEntityPacket`) on **1.21.0–1.21.1**.
- **`PlayerTeam.setColor`**: `Optional<TeamColor>` on **26.x** / `ChatFormatting` on **1.21.x**.

A single `.jar` works from **Paper 1.21 to 26.3**.

---

## Configuration

| File | Purpose |
|---|---|
| `config.yml` | Main configuration (engine, interface, chat, tablist, compatibility) |
| `visuals.yml` | Per-group visual profile (edited via `/elp → Visual`) |
| `presets.yml` | Presets (templates) of tags + effects |

Key settings in `config.yml`:

```yaml
interface:
  mode: AUTO          # AUTO | DIALOG | CHEST
  page-size: 24

visual:
  enabled: true
  group-selection: HIGHEST_WEIGHT   # HIGHEST_WEIGHT | PRIMARY
  nametag:
    mode: ABOVE       # ABOVE | REPLACE | OFF
    show-own: false
  client-mount: true  # rigid follow (client-side mount)
  view-distance: 48
  mobs:
    enabled: true
    packets: true
    max-per-player: 4
```

Full configuration reference: [Wiki → Configuration](wiki/03-configuration/01-main.md).

---

## Commands & permissions

### Commands

| Command | Description |
|---|---|
| `/elp` | Main panel (groups, players, inheritances, visual, settings) |
| `/elp reload` | Reload the plugin |
| `/elp preview` | Preview the tag/animation |
| `/elp debug [player]` | Debug and performance information |
| `/elp trace <perm>` | Trace where a permission comes from |
| `/elp effects` | The player toggles effects for themselves |
| `/elp preset list` | List presets |

Aliases: `/lpextras`, `/lpx`.

### Key permissions

| Permission | Description | Default |
|---|---|---|
| `lpextras.admin` | Full access (groups all below) | op |
| `lpextras.use` | Open `/elp` | op |
| `lpextras.visual` | Tag Studio / visual editor | op |
| `lpextras.mobs` | Configure visual mobs | op |
| `lpextras.mobs.see` | See other players' visual mobs | op |
| `lpextras.toggle` | Toggle effects for yourself | all |

See [`plugin.yml`](src/main/resources/plugin.yml) for the complete list.

---

## Integrations

- **LuckPerms** (required) — groups, permissions and prefixes.
- **PlaceholderAPI** (optional) — enables `%lpextras_tag%`, `%lpextras_name%`, `%lpextras_group%`,
  `%lpextras_color%`, `%lpextras_mode%`, and more.
- **TAB / NEZNAMY** (optional) — animated TAB list and nametag via placeholders.
- **Chat plugins** — compatible with third-party chat formatting.

See [Wiki → Placeholders & Integrations](wiki/04-commands/03-placeholders.md).

---

## Developer API

LPExtras exposes a public API for other plugins, also available through the Bukkit `ServicesManager`.

```java
LPExtrasAPI api = LPExtrasAPI.get();

// Register a custom movement, usable by any effect via its id
api.registerMovement("ZIGZAG", (phase, dist, f) -> {
    f.sx = dist * (2 * phase - 1);
});

// Read and edit a group's visual profile
VisualProfile vp = api.getOrCreateProfile("VIP");
Component tag = api.renderTag(player);
api.save();
```

**API methods:**

- `registerMovement(String id, MovementFunction fn)` / `unregisterMovement(String id)`
- `movements()` — list of registered movement ids
- `getProfile(String group)` / `getOrCreateProfile(String group)` / `getProfiles()`
- `save()` — persist `visuals.yml` and rebuild animations
- `getActiveGroup(Player)` — the group whose visual is active for a player
- `renderTag(Player)` — the current tag frame (gradient frozen at the current instant)
- `refresh(Player)` / `refreshAll()` — force an animation refresh
- `preview(Player, String group)` / `openPanel(Player)`

Full reference: [Wiki → Developers](wiki/05-developers/01-api-overview.md) and [`docs/12-api.md`](docs/12-api.md).

---

## Build & tests

LPExtras ships with a **JUnit 5 suite (34 tests)** covering the pure logic — `Durations`, `Text`,
gradients, movements and `MobSpec` parsing — alongside the runtime self-test (`/elp debug
selftest`), which verifies gradients, movements, panels, effects, LuckPerms integration, visual
mobs, the catalog, spawn/selection, variants and permissions.

The full build (compile + unit tests) runs with a single command:

```bash
mvn clean verify
```

> **Validation scope.** The 34 unit tests run in CI via `mvn -B verify` on every build/release.
> A live validation was additionally performed against a **Paper 1.21.1-133** test server with
> LuckPerms: the plugin loads (`8 visual profiles · 24 presets`), the `/elp debug selftest`
> completes with **0 failures**, and the `/elp debug` diagnostic reports the visual engine, NMS
> mob packets and `lpextras.mobs`/`lpextras.mobs.see` correctly. This live run is **not** a
> production deployment; production behaviour may differ with a real player base and add-ons.
>
> **Kept deprecation warnings.** The build reports two `[WARNING]` entries that are intentionally
> **not** removed, because no equivalent API preserves the feature:
> `Plugin.getDescription()` (the only way to read a plugin's declared permissions) and
> `Entity.setVisualFire(boolean)` (removing it would break the Blaze visual-fire effect). See
> [`docs/14-testes.md`](docs/14-testes.md#5-limitações-conhecidas-dos-testes).

---

## Documentation

The documentation is organized into two layers: a **full English Wiki** and the original
**Portuguese guides**.

### Wiki (English)

- **Getting Started** — [Welcome](wiki/01-getting-started/00-welcome.md) ·
  [Installation](wiki/01-getting-started/01-installation.md) ·
  [Requirements](wiki/01-getting-started/02-requirements.md) ·
  [First Steps](wiki/01-getting-started/03-first-steps.md)
- **Features** — [Animated Tags](wiki/02-features/01-animated-tags.md) ·
  [Gradients](wiki/02-features/02-gradients.md) ·
  [Visual Effects](wiki/02-features/03-visual-effects.md) ·
  [Visual Mobs](wiki/02-features/04-visual-mobs.md) ·
  [Animations](wiki/02-features/05-animations.md) ·
  [Presets](wiki/02-features/06-presets.md) ·
  [Administration Panel](wiki/02-features/07-admin-panel.md) ·
  [Permission Inspector](wiki/02-features/08-permission-inspector.md)
- **Configuration** — [Main Configuration](wiki/03-configuration/01-main.md) ·
  [Visual Configuration](wiki/03-configuration/02-visual.md) ·
  [Effects Configuration](wiki/03-configuration/03-effects.md) ·
  [Presets Configuration](wiki/03-configuration/04-presets.md) ·
  [Performance Settings](wiki/03-configuration/05-performance.md)
- **Commands** — [Commands Reference](wiki/04-commands/01-commands.md) ·
  [Permissions Reference](wiki/04-commands/02-permissions.md) ·
  [Placeholders](wiki/04-commands/03-placeholders.md)
- **Developers** — [API Overview](wiki/05-developers/01-api-overview.md) ·
  [Getting Started with the API](wiki/05-developers/02-api-getting-started.md) ·
  [Custom Animations](wiki/05-developers/03-custom-animations.md) ·
  [Integration Examples](wiki/05-developers/04-integration-examples.md)
- **Troubleshooting** — [Common Issues](wiki/06-troubleshooting/01-common-issues.md) ·
  [Compatibility Problems](wiki/06-troubleshooting/02-compatibility.md) ·
  [Debugging](wiki/06-troubleshooting/03-debugging.md) ·
  [FAQ](wiki/06-troubleshooting/04-faq.md)

### Portuguese guides

The original guides (01–15) live in [`docs/`](docs/). See [`docs/README.md`](docs/README.md)
for the index.

---

## FAQ

**Does LPExtras replace LuckPerms?**
No. It is an extension. All group/permission/prefix operations go through the official LuckPerms API.

**Does it need a resource pack or client mod?**
No. Everything is rendered server-side through packets.

**Which Paper versions are supported?**
Paper **1.21 through 26.3**, with a single jar. Paper ≥ 26.1 requires Java 25.

**Does it support Folia?**
No. `folia-supported: false` in `plugin.yml`.

**Does it work on Spigot/Bukkit/Fabric?**
No. It is compiled against the Paper API and uses Paper-only classes (Dialogs, registry events).

**Is client-side mount safe for teleports?**
Yes. The mount is client-side, so inter-world teleports, portals and `/tp` from other plugins are
not affected. See [Wiki → Troubleshooting](wiki/06-troubleshooting/01-common-issues.md).

More questions: [Wiki → FAQ](wiki/06-troubleshooting/04-faq.md).

---

## Support & community

- **Issues** — bug reports, feature requests and compatibility reports:
  [Open an issue](https://github.com/salkile/LPExtras/issues)
- **Discussions** — questions, ideas and community showcases:
  [LPExtras Discussions](https://github.com/salkile/LPExtras/discussions)
- **Documentation** — the [Wiki](wiki/) and [`docs/`](docs/) folders.

See [`SUPPORT.md`](SUPPORT.md) for support channels and expectations.

---

## Contributing

Contributions are welcome. Please read [`CONTRIBUTING.md`](CONTRIBUTING.md) and the
[`CODE_OF_CONDUCT.md`](CODE_OF_CONDUCT.md) before opening a pull request.

1. Fork the repository and create a branch.
2. Make your change (code, tests, or documentation).
3. Verify it compiles and the self-test passes.
4. Open a pull request using the template.

---

## Credits & license

**Developed by [tybakk (salkile)](https://github.com/salkile).**

LPExtras is released under the **MIT License** — see [`LICENSE`](LICENSE).

LPExtras extends **[LuckPerms](https://luckperms.net/)** and runs on **[Paper](https://papermc.io/)**.

<div align="center">

**LPExtras** — visual and administrative extension for LuckPerms on Paper.

</div>
