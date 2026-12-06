# Visual Configuration

The visual configuration is split between `config.yml` (engine-level) and `visuals.yml`
(per-group profiles).

## Engine-level visual settings (`config.yml`)

```yaml
visual:
  enabled: true
  group-selection: HIGHEST_WEIGHT

  nametag:
    mode: ABOVE
    above-offset: 0.55
    replace-offset: 0.28
    show-own: false
    hide-when-sneaking: true
    format: "<tag> <name>"
    background: "00000000"
    shadow: true
    see-through: false

  view-distance: 48
  transform-interval: 2
  text-interval: 2
  client-mount: true
  follow-smoothing: 2
  max-entities-per-player: 12

  fullbright: true
  preview-seconds: 15
```

| Setting | Default | Description |
|---|---|---|
| `view-distance` | 48 | Max distance (blocks) at which animations are visible to others. |
| `transform-interval` | 2 | Ticks between effect (item) updates. |
| `text-interval` | 2 | Ticks between tag text/gradient updates. |
| `client-mount` | true | Rigid client-side mount (no delay/oscillation). |
| `follow-smoothing` | 2 | Interpolation ticks for teleport follow (`client-mount: false`). |
| `max-entities-per-player` | 12 | Cap on display entities per player. |
| `fullbright` | true | Display entities stay bright (don't darken at night). |
| `preview-seconds` | 15 | Duration of the preview. |

## Per-group profiles (`visuals.yml`)

Each group has a **visual profile** with:

- **Tag** — text, gradient (mode, colors, cycle), tag style.
- **Effects** — a list of effects (ITEM, BLOCK, TEXT or MOB), each with type, material, movement,
  offsets, scale, animation, visibility and enabled flag.

Profiles are edited through **`/elp → Visual`** and saved to `visuals.yml`. You can also edit the
file directly, but prefer the panel to avoid formatting mistakes.

## Applying and previewing

- **★ Apply preset** — replace a group's visual with a preset.
- **◉ Preview** — show the group's visual to yourself for `preview-seconds`.
- **Salvar** — persist the profile.

## Next

- [Main Configuration](01-main.md)
- [Effects Configuration](03-effects.md)
