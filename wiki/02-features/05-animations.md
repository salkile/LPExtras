# Animations

LPExtras' animation engine drives every visual: the tag gradient, the attached effects and the visual
mobs all run on a **single shared clock**.

## The engine

- **One clock** — gradients, effects and mobs share the same timing, so everything stays in sync.
- **Shared frame cache** — lines of the tag are cached and reused, avoiding recomputation every
  frame (a JFR-verified optimization).
- **Only what is watched** — the engine animates only what at least one observer can see.
- **Pauses with no observers** — when nobody is watching, the animation for a player is paused to
  save performance.

## Frame timing

- `transform-interval` — ticks between effect (item) updates. Effects are interpolated client-side.
- `text-interval` — ticks between tag text/gradient updates.

## Movements

The 13 built-in movement types (see [Visual Effects](03-visual-effects.md)) compute a position and
transform for each effect frame. **Custom movements** can be registered through the API and used by
any effect via their id.

```java
LPExtrasAPI.get().registerMovement("ZIGZAG", (phase, dist, f) -> {
    f.sx = dist * (2 * phase - 1);
});
```

See [Custom Animations](../05-developers/03-custom-animations.md).

## Rigid follow vs teleport follow

- **`client-mount: true` (default)** — effects are mounted on the player client-side (rigid follow).
  No delay or oscillation, even flying or running. Teleports between worlds are unaffected.
- **`client-mount: false`** — effects follow the player by teleport, with `follow-smoothing`
  interpolation (ticks, 0–59). Use only if another packet plugin conflicts with client mount.

## Performance tuning

- `view-distance` — maximum distance (blocks) at which other players see the animations.
- `max-entities-per-player` — cap on display entities per player.
- `max-per-player` (mobs) — cap on visual mobs per player.
- `tablist.frames-per-cycle` — how many frames the color cycle is divided into in the TAB list
  (max 10 frames/second).

See [Performance Settings](../03-configuration/05-performance.md).

## Next

- [Visual Effects](03-visual-effects.md)
- [Performance Settings](../03-configuration/05-performance.md)
