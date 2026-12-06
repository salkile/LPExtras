# Compatibility Problems

LPExtras is built for **Paper 1.21 → 26.3**. These are the common compatibility issues.

## LPExtras will not load (NoClassDefFoundError)

LPExtras is compiled against the **Paper API** and uses Paper-only classes (native Dialogs, registry
events, `AsyncChatEvent`, etc.). It **will not load** on:

- Spigot / Bukkit
- Fabric
- Velocity / BungeeCord (proxies)
- Folia (`folia-supported: false`)

It loads on **Paper** and Paper forks that keep the Paper API namespace (e.g. **Purpur**, Leaves).

## Dialogs are not available (menus of chest)

Native Dialogs require **Paper 1.21.7+** (the Dialog API). On older versions (1.21 – 1.21.6), LPExtras
automatically falls back to **chest menus**. This is expected — the panel still works fully.

To force a mode, set `interface.mode` in `config.yml`:

```yaml
interface:
  mode: AUTO   # AUTO | DIALOG | CHEST
```

## Java version mismatch

- LPExtras targets **Java 21** bytecode.
- **Paper ≥ 26.1 requires Java 25.** Run the server with Java 25 for those versions.

A Java version mismatch produces `UnsupportedClassVersionError`. Match the server's Java to the
Paper version.

## TAB plugin conflicts

LPExtras detects TAB automatically and respects two options:

```yaml
compatibility:
  disable-tablist-with-tab-plugin: true   # LPExtras does not touch the TAB list
  force-above-with-tab-plugin: true      # REPLACE switches to ABOVE
```

To show the animated tag inside TAB, use the placeholders. See
[Placeholders](../04-commands/03-placeholders.md).

## Chat plugin conflicts

If you use EssentialsChat, LPC, VentureChat or similar, disable LPExtras' own chat formatting
(`chat.enabled: false`) and use `%lpextras_tag_chat%` in your chat plugin's format.

## PlaceholderAPI not registering

- Confirm PlaceholderAPI is installed and `compatibility.placeholderapi: true`.
- Restart the server (PlaceholderAPI expansions register on enable).

## Version-specific packet bridge

The NMS packet layer uses reflection with fallbacks:

- `EntityPositionSyncPacket` on **1.21.2+**.
- `TeleportEntityPacket` on **1.21.0–1.21.1**.
- `PlayerTeam.setColor`: `Optional<TeamColor>` on **26.x** / `ChatFormatting` on **1.21.x**.

These are handled automatically. If mobs do not render, run the self-test to check packet
availability on your version.

## Next

- [Common Issues](01-common-issues.md)
- [Debugging](03-debugging.md)
