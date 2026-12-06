# Permission Inspector

The **Permission Inspector** shows exactly where each permission comes from, detects conflicts,
duplicates and denials, and helps you reason about inheritances and contexts.

## Accessing

Open **`/elp → Permissions`** (requires `lpextras.permissions`, default: op).

## What it shows

- **Permission trace** — for a given permission node, which groups grant it, directly or through
  inheritance, and under which contexts.
- **Conflicts** — permissions that are both granted and denied, or that contradict each other.
- **Duplicates** — redundant permission entries.
- **Denied** — permissions explicitly denied.

## Tracing a permission

Use the command:

```
/elp trace <permission>
```

Example:

```
/elp trace essentials.fly
```

This opens a panel showing the origin of `essentials.fly` — direct grants, inherited grants and
context-specific rules (e.g. `world=world_nether`).

## Inheritances and contexts

The inspector understands LuckPerms **inheritances** and **contexts**. A permission may be granted
in one context (a specific world) and denied in another. The trace shows the effective result.

## Example output

For a node like `lpextras.selftest.node`, the trace reports how many groups were analyzed and any
conflicts detected (e.g. a `default` group that denies what a `vip` group inherits).

## Permissions

- `lpextras.permissions` — use the permission inspector (default: op).
- `lpextras.inheritance` — manage group inheritances (default: op).

## Next

- [Administration Panel](07-admin-panel.md)
- [Permissions Reference](../04-commands/02-permissions.md)
