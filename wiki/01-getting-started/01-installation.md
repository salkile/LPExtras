# Installation

This guide walks you through installing LPExtras on a Paper server.

## Prerequisites

Before installing, make sure you have:

- A **Paper** server (1.21 → 26.3).
- **LuckPerms** (required dependency) — see [Requirements](02-requirements.md).
- **Java 21+** (Paper ≥ 26.1 requires Java 25).

## Steps

1. **Download the jar.**
   Get the latest `LPExtras-1.4.0.jar` from the
   [Releases page](https://github.com/salkile/LPExtras/releases), or build it yourself (see
   [CONTRIBUTING.md](../../CONTRIBUTING.md)).

2. **Place the plugins.**
   Copy both jars into your server's `plugins/` folder:

   ```
   plugins/
   ├── LuckPerms-Bukkit-*.jar
   └── LPExtras-1.4.0.jar
   ```

3. **Restart the server.**
   Do **not** use `/reload` on a first install. A full restart ensures the plugin loads cleanly.

4. **Open the panel.**
   OP a player (or yourself) and run:

   ```
   /elp
   ```

   The LPExtras panel opens. If native Dialogs are available (Paper 1.21.7+), you get the native
   form UI; otherwise it falls back to chest menus automatically.

## Verify the installation

From the server console, run the self-test:

```bash
elp debug selftest
```

A passing self-test confirms gradients, movements, the panel, effects, LuckPerms, the visual engine
and the mob system are all working on your version.

## Updating

To update LPExtras:

1. Stop the server.
2. Replace `LPExtras-1.4.0.jar` in `plugins/` with the new version.
3. Start the server.

Your `visuals.yml`, `presets.yml` and LuckPerms data are preserved. See
[Migration between versions](../06-troubleshooting/01-common-issues.md) for major-version changes.

## Next

- [First Steps](03-first-steps.md) — apply a preset and see it in 5 minutes.
