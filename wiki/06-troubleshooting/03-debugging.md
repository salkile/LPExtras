# Debugging

How to diagnose LPExtras issues on your server.

## The self-test

The most useful diagnostic is the self-test, run from the console:

```bash
elp debug selftest
```

It exercises, on the running server:

- Gradients (all 9 modes, color-cycle continuity).
- Movements (all types, no NaN/Inf).
- The panel (Dialog build + chest items).
- Effects and rigid follow.
- LuckPerms (groups, tracer, conflicts).
- Gradient Studio (order, reorder, remove, clear, restore, HEX, apply, persistence).
- Mobs: packet availability, dynamic catalog, virtual entity creation, position sync, spawn
  diagnostics, selection flow (categories, search, pagination), variants, no-AI safety.
- The animation engine (real entities, spawned for a few seconds).

A passing self-test confirms the plugin is working on your version. A failing step points to the
area to investigate.

## `/elp debug`

`/elp debug [player]` shows runtime information:

- Active rigs and entities.
- Transform updates and text frames.
- **CPU time** of the engine (separate from wall-clock, which includes OS noise).

Enable `debug: true` in `config.yml` for more detailed debug output.

## `/elp trace <permission>`

Trace where a permission comes from — direct grants, inherited grants and context-specific rules.
Useful for permission conflicts.

## Server logs

Check `logs/latest.log` for:

- LPExtras load/enable messages.
- Warning or error lines from LPExtras.
- Plugin load order issues.

## spark

Paper bundles **spark** for profiling. If you suspect a performance issue, take a spark profile and
look for LPExtras-related frames.

## Common diagnostic checks

1. **Is the plugin enabled?** — look for `[LPExtras] LPExtras vX.Y.Z habilitado` in the log.
2. **Are packets available?** — the self-test reports mob packet availability.
3. **Is the group's visual active?** — `/elp debug` and the visual editor show the active profile.
4. **Are there exceptions?** — grep the log for `Exception`, `Caused by`, `ERROR`.

## Next

- [Common Issues](01-common-issues.md)
- [FAQ](04-faq.md)
