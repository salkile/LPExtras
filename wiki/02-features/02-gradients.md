# Gradients

LPExtras renders **continuous animated gradients** for tags, with **9 modes** and any number of
colors.

## The 9 gradient modes

| Mode | Description |
|---|---|
| `HORIZONTAL` | Colors flow horizontally across the text. |
| `VERTICAL` | Colors flow vertically. |
| `DIAGONAL` | Colors flow diagonally. |
| `PULSE` | Colors pulse (expand and contract). |
| `REVERSE` | Like horizontal, but reversed direction. |
| `CYCLIC` | The color palette loops continuously. |
| `STEPPED` | Colors advance in discrete steps. |
| `GLOW` | A glowing gradient effect. |
| `STATIC` | No animation — a fixed gradient. |

## Colors

You can use **any number of colors**. Colors are specified as hex (e.g. `#7F5AF0`, `#2CB67D`).
The gradient cycles continuously.

## Cycle

`tag.cycle` controls the cycle duration in seconds. A continuous cycle means the colors never stop
moving.

## Where gradients apply

Gradients apply to:

- The **tag above the head**.
- The **chat prefix** (same gradient, frozen at the current frame).
- The **TAB list** entry (via placeholders, letter by letter in hex).

All three use the **same clock**, so they stay in sync.

## Readable colors

In chat and the TAB list, very dark colors are lightened just enough (`readable-colors`) to stay
legible on the dark background. The message text itself is never colored.

## Next

- [Animated Tags](01-animated-tags.md)
- [Visual Effects](03-visual-effects.md)
