# Custom Animations

LPExtras lets you register **custom movements** through the API. A custom movement is a function
that computes an effect's position and transform for each animation phase.

## MovementFunction

```java
@FunctionalInterface
public interface MovementFunction {
    void apply(double phase, double distance, MovementFrame frame);
}
```

| Parameter | Description |
|---|---|
| `phase` | Animation phase, 0..1 (may wrap for cyclic movements). |
| `distance` | The configured distance/scale reference of the effect. |
| `frame` | Mutable output object with `sx`, `sy`, `sz` (position), `wx`, `wy`, `wz` (world/rotation), `scale`, `alpha` (transparency), `spin`. |

## Registering a movement

```java
LPExtrasAPI api = LPExtrasAPI.get();

api.registerMovement("ZIGZAG", (phase, dist, f) -> {
    f.sx = dist * (2 * phase - 1);
});

// Remove it later if needed
api.unregisterMovement("ZIGZAG");
```

## Using a custom movement

After registering, reference the movement by its id in an effect's configuration (via the visual
editor or `visuals.yml`):

```yaml
effects:
  - type: TEXT
    material: "★"
    movement: ZIGZAG
    distance: 1.5
```

## Built-in movements

The 13 built-in movements are: `STATIC`, `HORIZONTAL`, `VERTICAL`, `ORBITAL`, `PULSE`, `ROTATE`,
`FLOAT`, `SWEEP`, `BOUNCE`, `CIRCULAR`, `FADE`, `SPIRAL`, `FALL`. See
[Visual Effects](../02-features/03-visual-effects.md).

## Tips

- Keep computations cheap — the movement runs every frame for every effect using it.
- `phase` is in 0..1; for a back-and-forth motion, use a triangle wave (e.g. `Math.abs(2 * phase - 1)`
  for a sawtooth, or `Math.sin` for smooth).
- Use `frame.alpha` for fade effects and `frame.scale` for scaling.
- `frame.spin` rotates the entity.

## Next

- [API Overview](01-api-overview.md)
- [Integration Examples](04-integration-examples.md)
