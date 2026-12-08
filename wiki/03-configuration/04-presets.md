# Presets Configuration

Presets are stored in **`presets.yml`** and are templates of a tag + effects. They let you apply a
complete visual setup to a group in one click.

## Bundled presets

LPExtras ships with **24 ready-made presets** covering visual themes (Sword Sweep, Snowfall,
Aurora, Neon, Eclipse, Fire Trail, Void, Pulse, Rainbow, Golden Orbit), plus member, staff and
rank styles. Examples include Sword Sweep, member gradients and other themes.

## Preset structure

A preset contains:

- **Tag** — text, gradient (mode, colors, cycle), tag style.
- **Effects** — a list of effects (ITEM, BLOCK, TEXT or MOB).
- **Description** — a short label shown in the preset list.
- **Keep text** — whether applying the preset preserves the group's existing tag text.

## Managing presets

From **`/elp → Presets`**:

- **List** — browse all presets (paginated).
- **Open** — inspect a preset's gradient and effects.
- **Apply** — apply a preset to a target group (pick the group in the panel).
- **Preview** — preview a preset on yourself.
- **Export** — save a preset to `presets/export/<id>.yml`.
- **Delete** — remove a preset (with confirmation).

## Import

Drop `.yml` preset files into:

```
plugins/LPExtras/presets/import/
```

Then open **`/elp → Presets → ⇩ Import presets** to import them.

## Applying a preset

When you apply a preset, it replaces the group's gradient and effects. If the preset does not keep
the tag text (or the tag text is blank), the group's tag text is also replaced.

## Permissions

- `lpextras.presets` — manage, import and export presets (default: op).

## Next

- [Presets feature](../02-features/06-presets.md)
- [Main Configuration](01-main.md)
