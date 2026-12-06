# Permissions Reference

LPExtras permissions are defined in `plugin.yml`. All section permissions default to **op** unless
noted otherwise.

## Overview

| Permission | Description | Default |
|---|---|---|
| `lpextras.admin` | Full access (groups all below). | op |
| `lpextras.use` | Open `/elp`. | op |
| `lpextras.groups` | Create, edit and delete LuckPerms groups. | op |
| `lpextras.inheritance` | Manage group inheritances. | op |
| `lpextras.permissions` | Use the permission inspector / tracer. | op |
| `lpextras.visual` | Access the Tag Studio / visual editor. | op |
| `lpextras.mobs` | Use and configure visual mobs. | op |
| `lpextras.mobs.see` | See other players' visual mobs (visibility override). | op |
| `lpextras.players` | Manage players (groups, individual permissions). | op |
| `lpextras.reload` | Reload the LPExtras. | op |
| `lpextras.preview` | Preview tags/animations. | op |
| `lpextras.presets` | Manage, import and export presets. | op |
| `lpextras.settings` | Change visual engine settings. | op |
| `lpextras.debug` | View debug information. | op |
| `lpextras.toggle` | Toggle effects for yourself (`/elp effects`). | **all** |

## `lpextras.admin`

Grants all the permissions below. Use this for full administrators.

```yaml
lpextras.admin:
  default: op
  children:
    lpextras.use: true
    lpextras.groups: true
    lpextras.permissions: true
    lpextras.visual: true
    lpextras.players: true
    lpextras.reload: true
    lpextras.preview: true
    lpextras.presets: true
    lpextras.settings: true
    lpextras.debug: true
    lpextras.inheritance: true
```

## `lpextras.toggle`

The only permission that defaults to **all** players. It lets a player toggle the display of effects
for themselves via `/elp effects`, without granting any administrative control.

## Recommendations

- Give **`lpextras.admin`** (or the granular permissions) to administrators only.
- Leave **`lpextras.toggle`** at `all` so players can control their own effects.
- Use the granular permissions to delegate specific areas (e.g. `lpextras.visual` to a tag designer
  without full admin access).

## Next

- [Commands Reference](01-commands.md)
- [Placeholders](03-placeholders.md)
