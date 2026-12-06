# Requirements

LPExtras has a small, well-defined set of requirements.

## Required

| Requirement | Notes |
|---|---|
| **Paper** | 1.21 → 26.3. A single jar supports the whole range via a reflection-based version bridge. |
| **LuckPerms** | Mandatory dependency. LPExtras is an extension of LuckPerms. |
| **Java 21+** | The bytecode targets Java 21. Paper ≥ 26.1 requires **Java 25**. |

## Optional

| Plugin | Purpose |
|---|---|
| **PlaceholderAPI** | Enables the `%lpextras_*%` placeholders (tag, name, group, color, mode, …). |
| **TAB (NEZNAMY)** | Animated TAB list and nametag via placeholders. LPExtras detects TAB automatically. |
| **Chat plugins** | Compatible with third-party chat formatting (EssentialsChat, LPC, VentureChat…). |

## Not supported

- **Folia** — `folia-supported: false` in `plugin.yml`.
- **Spigot / Bukkit / Fabric / Velocity / BungeeCord** — LPExtras is compiled against the Paper API
  and uses Paper-only classes (native Dialogs, registry events). It will **not load** on these
  loaders.

## Version bridge

The NMS packet layer is resolved by reflection at startup with automatic fallbacks:

- **`EntityPositionSyncPacket`** (`ClientboundEntityPositionSyncPacket.of`) on **1.21.2+**.
- **`TeleportEntityPacket`** (`ClientboundTeleportEntityPacket`) on **1.21.0–1.21.1**.
- **`PlayerTeam.setColor`**: `Optional<TeamColor>` on **26.x** / `ChatFormatting` on **1.21.x**.

This is why a single jar works from Paper 1.21 to 26.3.

## Mobs catalog per version

The visual mob catalog is dynamic and version-dependent:

- **82 mobs** on 1.21.1.
- **90 mobs** on 26.3.

See [Visual Mobs](../02-features/04-visual-mobs.md).
