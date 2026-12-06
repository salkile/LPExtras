# API Overview

LPExtras exposes a public API for other plugins, available as a singleton and through the Bukkit
`ServicesManager`.

## Getting the API

```java
import dev.lpextras.api.LPExtrasAPI;

LPExtrasAPI api = LPExtrasAPI.get();
```

`LPExtrasAPI.get()` throws `IllegalStateException` if LPExtras is not enabled. It is also exposed
via the Bukkit `ServicesManager`:

```java
LPExtrasAPI api = Bukkit.getServicesManager().load(LPExtrasAPI.class);
```

## API surface

| Method | Description |
|---|---|
| `registerMovement(String id, MovementFunction fn)` | Register a custom movement, usable by any effect via its id. |
| `unregisterMovement(String id)` | Remove a registered movement. |
| `movements()` | List of registered movement ids. |
| `getProfile(String group)` | The visual profile of a LuckPerms group (null if none). |
| `getOrCreateProfile(String group)` | Get or create a group's visual profile. |
| `getProfiles()` | All visual profiles. |
| `save()` | Persist `visuals.yml` and rebuild animations. |
| `getActiveGroup(Player)` | The group whose visual is active for a player (null if none). |
| `renderTag(Player)` | The current tag frame (gradient frozen at the current instant). |
| `refresh(Player)` | Force an animation refresh for a player. |
| `refreshAll()` | Force a refresh for all players. |
| `preview(Player, String group)` | Show a group's visual to a player. |
| `openPanel(Player)` | Open the main panel (respecting permissions). |

## MovementFunction

A movement computes the effect's position and transform for a phase of the animation.

```java
@FunctionalInterface
public interface MovementFunction {
    void apply(double phase, double distance, MovementFrame frame);
}
```

- `phase` — animation phase, 0..1 (may wrap for cyclic movements).
- `distance` — the configured distance/scale reference.
- `frame` — mutable output (`sx`, `sy`, `sz`, `wx`, `wy`, `wz`, `scale`, `alpha`, `spin`).

See [Custom Animations](03-custom-animations.md).

## VisualProfile

A group's visual profile contains:

- **Tag** — text, gradient (mode, colors, cycle), tag style.
- **Effects** — a list of `EffectSpec` (ITEM, BLOCK, TEXT or MOB).

You can read and modify profiles and call `save()` to persist changes.

## Next

- [Getting Started with the API](02-api-getting-started.md)
- [Custom Animations](03-custom-animations.md)
