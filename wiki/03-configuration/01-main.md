# Main Configuration

The main configuration lives in **`config.yml`**, generated on first startup. Changes are applied
immediately and saved when you click **Salvar** in the Settings panel, or by restarting.

## Files

| File | Purpose |
|---|---|
| `config.yml` | Main configuration (engine, interface, chat, tablist, compatibility). |
| `visuals.yml` | Per-group visual profile (edited via `/elp → Visual`). |
| `presets.yml` | Presets (templates) of tags + effects. |

## `interface`

```yaml
interface:
  mode: AUTO          # AUTO | DIALOG | CHEST
  page-size: 24       # items per page in lists
  click-sound: "ui.button.click"   # vanilla sound key; empty to disable
```

## `visual` (top-level)

```yaml
visual:
  enabled: true
  group-selection: HIGHEST_WEIGHT   # HIGHEST_WEIGHT | PRIMARY
```

- `enabled` — toggle the entire visual engine.
- `group-selection` — how the active visual profile is chosen:
  - `HIGHEST_WEIGHT` — the highest-weight group with an active visual profile.
  - `PRIMARY` — only the primary LuckPerms group.

## `nametag`

```yaml
  nametag:
    mode: ABOVE       # ABOVE | REPLACE | OFF
    above-offset: 0.55
    replace-offset: 0.28
    show-own: false
    hide-when-sneaking: true
    format: "<tag> <name>"
    background: "00000000"   # ARGB hex; 00000000 = transparent
    shadow: true
    see-through: false
```

See [Animated Tags](../02-features/01-animated-tags.md) for the modes.

## `chat`

```yaml
chat:
  enabled: true
  format: "<tag> <name><dark_gray> » </dark_gray><white><message>"
  readable-colors: true
```

- `enabled` — format chat with the group tag.
- `format` — uses `<tag>`, `<name>`, `<message>` and PlaceholderAPI placeholders.
- `readable-colors` — lighten very dark tag colors for legibility.

If you already use another chat plugin, disable this and use `%lpextras_tag_chat%` in that plugin's
format instead.

## `tablist`

```yaml
tablist:
  enabled: true
  interval: 2
  format: "<tag> <name>"
  frames-per-cycle: 20
  max-packets-per-second: 2000
  readable-colors: true
```

See [Placeholders](../04-commands/03-placeholders.md) for using the tag in the TAB list with the
TAB plugin.

## `compatibility`

```yaml
compatibility:
  disable-tablist-with-tab-plugin: true
  force-above-with-tab-plugin: true
  placeholderapi: true
```

- `disable-tablist-with-tab-plugin` — if TAB is installed, LPExtras does not touch the TAB list.
- `force-above-with-tab-plugin` — if TAB is installed and the mode is `REPLACE`, switch to `ABOVE`.
- `placeholderapi` — register the `%lpextras_*%` placeholders.

## `debug`

```yaml
debug: false
```

Enables debug output in `/elp debug`.

## Next

- [Visual Configuration](02-visual.md)
- [Effects Configuration](03-effects.md)
