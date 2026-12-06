# FAQ

Frequently asked questions about LPExtras.

## General

### Does LPExtras replace LuckPerms?
No. It is an extension. All group, permission, inheritance and prefix operations go through the
official LuckPerms API. If you remove LPExtras, your LuckPerms data is untouched.

### Does it need a resource pack or client mod?
No. Everything is rendered server-side through packets (display entities, scoreboard teams, native
Dialogs).

### Which Paper versions are supported?
Paper **1.21 through 26.3**, with a single jar. Paper ≥ 26.1 requires Java 25.

### Which Java version do I need?
**Java 21+**. Paper ≥ 26.1 requires **Java 25**.

### Does it support Folia?
No. `folia-supported: false` in `plugin.yml`.

### Does it work on Spigot/Bukkit/Fabric?
No. It is compiled against the Paper API and uses Paper-only classes. It will not load on those
loaders. It works on Paper and Paper forks that keep the Paper API namespace (e.g. Purpur).

## Visuals

### How many mobs are in the catalog?
**82** on Paper 1.21.1 and **90** on Paper 26.3, across 5 categories. The catalog is dynamic and
version-dependent.

### Can visual mobs damage players or drop items?
No. They are purely visual: no AI, no collision, no damage, no drops.

### Do I need a client mod to see the mobs?
No. They are spawned via NMS packets and rendered server-side.

### How do I search for a mob in the catalog?
Use the **search** field (by name or ID) in the mob catalog. Filter by **category** and navigate the
**pages** — all mobs are accessible, not just the first page.

### Can I register my own animation/movement?
Yes, through the [API](../05-developers/03-custom-animations.md).

## Configuration

### How do I show the tag in the TAB list with the TAB plugin?
Use the `%lpextras_tag%` / `%lpextras_name%` placeholders in TAB's config. See
[Placeholders](../04-commands/03-placeholders.md).

### How do I stop LPExtras from formatting chat?
Set `chat.enabled: false` and use `%lpextras_tag_chat%` in your chat plugin's format.

### What is rigid follow?
`client-mount: true` (default) mounts tags and effects on the player client-side like a vanilla
nametag — no delay or oscillation, even while flying. Teleports between worlds are unaffected.

### How do I update LPExtras?
Stop the server, replace the jar in `plugins/`, restart. Your data is preserved.

## Support

### Where do I report a bug?
Open an issue using the [Bug Report template](https://github.com/salkile/LPExtras/issues/new).

### Where do I ask a question?
Use [GitHub Discussions → Questions & Answers](https://github.com/salkile/LPExtras/discussions).

## Next

- [Common Issues](01-common-issues.md)
- [Support](../../SUPPORT.md)
