# Presets

Presets are **ready-made templates** of a tag + effects. Apply a preset to a group in one click,
preview it, export it, or import it from a file.

## Bundled presets

LPExtras ships with **24 ready-made presets** built into `presets.yml` — visual themes (Sword
Sweep, Aurora, Neon…), lightweight member styles, and staff/rank styles. List them with a colored
preview in chat via `/elp preset list`.

## Applying a preset

1. Open **`/elp → Visual`** and pick a group.
2. Open the visual editor and click **★ Apply preset**.
3. Choose a preset from the list.

The preset replaces the group's gradient, effects and (optionally) the tag text. Depending on the
preset, the tag text may be preserved or replaced.

## Preview

Click **◉ Preview** to see the preset applied to you for 15 seconds (`preview-seconds`) before
committing.

## Export and import

- **Export** — save a preset to `presets/export/<id>.yml`.
- **Import** — drop `.yml` files into `plugins/LPExtras/presets/import/`, then use
  **⇩ Import presets** in the presets panel.

## Managing presets

From **`/elp → Presets`** you can:

- List all presets.
- Open a preset to inspect its gradient and effects.
- Apply a preset to a target group.
- Preview a preset.
- Export a preset.
- Delete a preset.

## Permissions

- `lpextras.presets` — manage, import and export presets (default: op).

## Next

- [Administration Panel](07-admin-panel.md)
- [Presets Configuration](../03-configuration/04-presets.md)
