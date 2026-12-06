# Visual Effects

LPExtras attaches **display-entity effects** to the tag: real items, miniature blocks and symbols.
They are mounted on the player alongside the tag and move with it.

## Effect types

| Type | Entity | Examples | Notes |
|---|---|---|---|
| **ITEM** | Item Display | Swords, `NETHER_STAR`, `TOTEM_OF_UNDYING`, player heads (`%owner%`), creeper heads | Accepts glow, rotation and tilt. |
| **BLOCK** | Block Display | `AMETHYST_CLUSTER`, `BEACON`, `DIAMOND_BLOCK`, `SEA_LANTERN` | Miniature block, same behavior as items. |
| **TEXT** | Text Display | `★` `✦` `✧` `◆` `❄` `❀` `♛` `⚡` `❤` | Color follows the gradient (if synced). Supports fade (transparency). |

> **Tip:** for a snow/petal effect, use a **Symbol** (`❄`, `❀`, `✿`) with the **`FALL`** movement
> and 3 to 6 copies.

## The 13 movement types

| Movement | Description | Typical use |
|---|---|---|
| `STATIC` | Fixed at the configured position | A crown above the tag |
| `HORIZONTAL` | Crosses the tag left to right (and back) | A sliding star |
| `VERTICAL` | Moves up and down | An indicator arrow |
| `ORBITAL` | Circles the head (front and back) | Orbs, stars, "rings" |
| `PULSE` | Smoothly scales up and down | A pulsing heart |
| `ROTATE` | Rotates on its own axis | A spinning item |
| `FLOAT` | Rises and falls with a gentle sway | A floating head |
| `SWEEP` | Sweeps across the tag and disappears (like a slash) | **Sword Sweep** |
| `BOUNCE` | Bounces | A bouncy icon |
| `CIRCULAR` | Moves in a circle | Orbital decoration |
| `FADE` | Fades in and out | A pulsing glow |
| `SPIRAL` | Spirals around the tag | A swirling effect |
| `FALL` | Falls downward | Snow, petals, embers |

**Register your own movement** through the [API](../05-developers/02-api-getting-started.md).

## Configuration

Effects are configured per group in the visual editor (`/elp → Visual`). Each effect has a type,
material, movement, position offsets, scale, animation toggle and visibility.

## Performance

Effects use native display entities attached to the player. The engine only animates what someone
is watching and pauses when there are no observers. `max-entities-per-player` (default 12) protects
performance.

## Next

- [Gradients](02-gradients.md)
- [Animations](05-animations.md)
