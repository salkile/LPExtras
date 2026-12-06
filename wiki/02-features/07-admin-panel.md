# Administration Panel

The LPExtras administration panel is opened with **`/elp`** (aliases: `/lpextras`, `/lpx`). It is the
central place to manage groups, players, inheritances, visuals, presets and settings.

## Rendering

The panel uses **native Paper Dialogs** (Paper 1.21.7+) — forms with fields, sliders and selection
boxes. On versions without the Dialog API, it **automatically falls back to chest menus**.

You can force the interface mode in `config.yml`:

```yaml
interface:
  mode: AUTO   # AUTO | DIALOG | CHEST
```

- `AUTO` — native Dialogs when available, chest menus otherwise (default).
- `DIALOG` — force Dialogs (falls back to chest automatically if unavailable).
- `CHEST` — always use chest menus (useful with older clients via ViaVersion).

You can also toggle the interface for yourself from the main panel.

## Sections

| Section | Description |
|---|---|
| **Groups** | Create, edit and manage LuckPerms groups. |
| **Visual** | Tag Studio / visual editor: gradients, effects, mobs, presets. |
| **Permissions** | Permission inspector: trace, conflicts, denied permissions. |
| **Players** | Player groups, individual permissions and data. |
| **Inheritances** | Organize the group hierarchy. |
| **Presets** | Templates of tags and effects. |
| **Settings** | Engine, performance and integration settings. |

## Navigation

Every panel has a **← Voltar** (back) button and a **Fechar** (close) button. Actions that need
confirmation (like deleting) open a confirmation panel.

## Permissions

Opening `/elp` requires `lpextras.use` (default: op). Each section is gated by its own permission
(see [Permissions Reference](../04-commands/02-permissions.md)). `lpextras.admin` grants all of them.

## Next

- [Permission Inspector](08-permission-inspector.md)
- [Commands Reference](../04-commands/01-commands.md)
