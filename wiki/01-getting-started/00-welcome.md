# Welcome to LPExtras

**LPExtras** is a visual and administrative extension for **LuckPerms** on **Paper** servers.

It takes the groups, permissions and prefixes you already manage in LuckPerms and turns them into
**animated, synchronized visuals**: tags above the head, in chat and in the TAB list — all rendered
server-side through packets, **without a resource pack and without any client-side mod**.

## What LPExtras is

- **Animated group tags** — the group's prefix is rendered as a live, animated tag above the head,
  in chat and in the TAB list, all on the same clock.
- **Gradients and effects** — continuous animated gradients plus display-entity effects (items,
  blocks, symbols) attached to the tag.
- **Visual mobs** — virtual Vanilla creatures spawned via NMS packets, purely visual.
- **An admin panel** — `/elp`, built on Paper's native Dialogs (with chest-menu fallback), to manage
  groups, players, permissions and visuals.
- **A public API** — so other plugins can register movements, read profiles and render tags.

## What LPExtras is not

LPExtras **does not replace LuckPerms**. Every group, permission, inheritance, prefix and weight
operation is performed through the official LuckPerms API. There is no second permission system.
If you remove LPExtras, your LuckPerms data is untouched.

## How it renders

LPExtras uses server-side packets and Paper's native APIs (display entities, native Dialogs,
scoreboard teams) plus a reflection-based version bridge. That is why a **single jar** works from
**Paper 1.21 to 26.3**.

## Where to go next

- [Installation](01-installation.md) — put the plugin on your server.
- [Requirements](02-requirements.md) — what you need before installing.
- [First Steps](03-first-steps.md) — apply a preset and see it in 5 minutes.
