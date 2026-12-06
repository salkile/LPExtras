# Visual Mobs

The **Visual Mobs** feature spawns virtual **Vanilla creatures** (cows, creepers, axolotes, the
Ender Dragon…) next to the tag. They are **purely visual**: no AI, no collision, no damage, no
drops, and **no client-side mod**.

## How it works

- Mobs are created via **NMS packets** as virtual entities attached to the player.
- They are **not** spawned in the world: no AI, no collision, no damage.
- Rendering uses the same packet bridge as the rest of LPExtras, so it works across Paper 1.21 → 26.3.

## The catalog

The catalog is **dynamic** — it discovers every spawnable `Mob` entity available in the running
server's API. It is organized into **5 categories**:

| Category | Examples | 1.21.1 | 26.3 |
|---|---|:---:|:---:|
| **Animals** | cow, pig, chicken, horse, sheep… | 21 | 21 |
| **Passive special** | Allay, Sniffer, turtle, axolote, parrot, dolphin… | 12 | 15 |
| **Neutral creatures** | bee, wolf, fox, enderman, iron golem… | 13 | 13 |
| **Hostile creatures** | zombie, creeper, skeleton, witch, wither skeleton… | 31 | 36 |
| **Special creatures** | Warden, Wither, Ender Dragon, Elder Guardian… | 5 | 5 |

Only **spawnable** entities are included — those the Minecraft API allows to create via
`World#createEntity`, guaranteeing the virtual mob can be created without error.

## Selecting a mob

In the mob editor:

1. Open the **mob catalog**.
2. Choose a **category** (Animals, Passive special, Neutral, Hostile, Special).
3. Use the **search** (by name or ID) to filter.
4. Navigate the **pages** to reach any mob — all mobs in the category (and the search) are
   accessible, not just the first page.
5. Select the mob and configure it.

## Editor options

- **Behavior** — how the mob moves relative to the tag (Float, Follow, Orbit, etc.).
- **Orientation** — facing direction.
- **Visibility** — visibility rules.
- **Positioning** — horizontal offset, frontal distance, height relative to the tag, scale.
- **Animation** — toggle animation; pick a native animation where the mob supports options.
- **Baby** — baby/adult variant (where supported).
- **Variant / Sub-variant / Color / Second color** — breed/color variants where the mob supports them.
- **Glow** — glowing outline.
- **Enabled** — toggle the effect.

## Performance

`mobs.max-per-player` (default 4) limits how many visual mobs a single player can have.

## Next

- [Visual Effects](03-visual-effects.md)
- [Main Configuration](../03-configuration/01-main.md)
