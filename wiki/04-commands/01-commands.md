# Commands Reference

All LPExtras commands are accessed through **`/elp`**.

## Main command

```
/elp [reload|preview|debug|version|trace|player|group|effects|menu|preset]
```

**Aliases:** `/lpextras`, `/lpx`

## Subcommands

| Command | Description | Permission |
|---|---|---|
| `/elp` | Open the main panel (groups, players, inheritances, visual, settings). | `lpextras.use` |
| `/elp reload` | Reload the plugin (config, visuals, presets). | `lpextras.reload` |
| `/elp preview` | Preview the tag/animation on yourself. | `lpextras.preview` |
| `/elp debug [player]` | Debug and performance information. | `lpextras.debug` |
| `/elp trace <permission>` | Trace where a permission comes from. | `lpextras.permissions` |
| `/elp effects` | Toggle effects for yourself. | `lpextras.toggle` (all) |
| `/elp preset list` | List presets. | `lpextras.presets` |
| `/elp version` | Show the LPExtras version and build info. | `lpextras.debug` |

## Console commands

The self-test runs from the console (or as a player with the `lpextras.debug` permission):

```bash
elp debug selftest
```

This exercises gradients, movements, the panel, effects, LuckPerms, the visual engine and the mob
system, and reports a pass/fail summary.

## Panel navigation

The `/elp` panel is the primary interface. Subcommands open specific panels; the main panel provides
navigation to Groups, Visual, Permissions, Players, Inheritances, Presets and Settings.

See [Administration Panel](../02-features/07-admin-panel.md).

## Next

- [Permissions Reference](02-permissions.md)
- [Placeholders](03-placeholders.md)
