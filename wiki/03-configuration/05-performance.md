# Performance Settings

LPExtras is built to be lightweight. These settings let you tune the engine for your server size.

## Key settings (`config.yml`)

```yaml
visual:
  view-distance: 48
  transform-interval: 2
  text-interval: 2
  client-mount: true
  max-entities-per-player: 12

  mobs:
    enabled: true
    packets: true
    max-per-player: 4

tablist:
  frames-per-cycle: 20
  max-packets-per-second: 2000
```

## Tuning guide

### Animation load

- **`view-distance`** — the max distance at which other players see the animations. Lower it on
  busy servers to reduce the number of active rigs.
- **`transform-interval` / `text-interval`** — increase to update less often (lower packet/CPU
  load, less smooth animation). Decrease for smoother animation at higher cost.
- **`max-entities-per-player`** — cap on display entities per player. Lower on weaker hardware.
- **`mobs.max-per-player`** — cap on visual mobs per player.

### TAB list load

- **`tablist.frames-per-cycle`** — how many frames the color cycle is divided into (max 10
  frames/second). Lower = fewer packets, less smooth. Higher = smoother, more packets. On large
  servers, lower it (e.g. 12) instead of raising the TAB refresh interval.
- **`tablist.max-packets-per-second`** — ceiling on tablist packets per second; changes are
  distributed to stay under it.

### The engine

- **`client-mount: true`** — rigid client-side mount is the most efficient follow mode. Only disable
  if another packet plugin conflicts.
- **Shared frame cache** — tag lines are cached and reused, avoiding recomputation every frame
  (verified with JFR).
- **Pauses with no observers** — animations pause when nobody is watching.

## Measuring

Use `/elp debug` to see the engine cost:

- Number of active rigs and entities.
- Transform updates and text frames.
- **CPU time** of the engine (separate from wall-clock, which includes OS noise).

For deeper profiling, Paper bundles **spark**.

## Measured reference

These numbers come from a small virtual machine (2 vCPUs) — measure on your own server with
`/elp debug` and spark:

- Engine cost with 8 rigs animating: **~0.02 ms/tick**.
- With a player + 7 entities animating: **~0.26 ms/tick**.
- With 2 players online: **~0.5 ms/tick** average, **~0.43 ms** CPU, ~3 ms peak.

## Next

- [Animations](../02-features/05-animations.md)
- [Debugging](../06-troubleshooting/03-debugging.md)
