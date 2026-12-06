# Effects Configuration

Effects are configured per group in the visual editor (`/elp → Visual`). Each effect is a display
entity attached to the tag.

## Effect structure

An effect has:

- **Type** — `ITEM`, `BLOCK`, `TEXT` or `MOB`.
- **Material** — the item/block/mob identifier.
- **Movement** — one of the 13 built-in movements (or a custom one registered via the API).
- **Position** — horizontal offset (`ox`), frontal distance (`oz`), height relative to the tag.
- **Scale** — size multiplier.
- **Animation** — animation toggle and, where supported, a native animation choice.
- **Visibility** — visibility rules.
- **Glow** — glowing outline.
- **Enabled** — toggle the effect.

## Types in detail

### ITEM

Item Display entities: swords, `NETHER_STAR`, `TOTEM_OF_UNDYING`, player heads (`%owner%`),
creeper heads. Accepts glow, rotation and tilt.

### BLOCK

Block Display entities: `AMETHYST_CLUSTER`, `BEACON`, `DIAMOND_BLOCK`, `SEA_LANTERN`. Miniature
block with the same behavior as items.

### TEXT

Text Display symbols: `★` `✦` `✧` `◆` `❄` `❀` `♛` `⚡` `❤`. The color follows the gradient (if
synced). Supports fade (transparency).

### MOB

Visual mobs — virtual Vanilla creatures spawned via NMS packets. See
[Visual Mobs](../02-features/04-visual-mobs.md).

## Movements

The 13 built-in movements are listed in [Visual Effects](../02-features/03-visual-effects.md).
Custom movements can be registered through the API and referenced by id.

## Positioning

- `ox` — horizontal offset (blocks), range −3 to 3.
- `oz` — frontal distance (blocks), range −3 to 3.
- `height` — height relative to the tag, range −2 to 2.
- `scale` — size multiplier, range 0.0625 to 2.

Distance 0 means automatic (based on the tag width).

## Performance

Each effect uses a display entity. `max-entities-per-player` (default 12) caps the total per player,
and `mobs.max-per-player` (default 4) caps visual mobs.

## Next

- [Visual Configuration](02-visual.md)
- [Animations](../02-features/05-animations.md)
