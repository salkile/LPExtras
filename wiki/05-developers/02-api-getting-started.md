# Getting Started with the API

A minimal example: obtain the API, register a custom movement, read a group's profile and render a
tag.

## Dependency

To use the LPExtras API from another plugin, depend on the jar (or the built artifact). The API
classes are in `dev.lpextras.api`.

## Example

```java
import dev.lpextras.api.LPExtrasAPI;
import dev.lpextras.visual.VisualProfile;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class MyPlugin extends JavaPlugin {

    @Override
    public void onEnable() {
        LPExtrasAPI api = LPExtrasAPI.get();

        // 1. Register a custom movement
        api.registerMovement("ZIGZAG", (phase, dist, f) -> {
            f.sx = dist * (2 * phase - 1);
        });

        // 2. Read a group's visual profile
        VisualProfile vip = api.getOrCreateProfile("VIP");
        // ... modify vip.tag / vip.effects ...
        api.save();

        // 3. Render a player's current tag frame
        Player player = Bukkit.getPlayer("Notch");
        if (player != null) {
            Component tag = api.renderTag(player);
            // use the component...
        }
    }
}
```

## Via ServicesManager

If you prefer not to hard-reference the class, use the Bukkit services manager:

```java
LPExtrasAPI api = Bukkit.getServicesManager().load(LPExtrasAPI.class);
if (api == null) {
    getLogger().warning("LPExtras is not enabled");
    return;
}
```

## When the API is available

`LPExtrasAPI.get()` throws `IllegalStateException` if LPExtras is not enabled. Grab the API in your
plugin's `onEnable()` (after LPExtras has loaded) or lazily when needed, and handle the
`IllegalStateException`.

## What you can do

- **Register custom movements** and use them in any effect by id.
- **Read and edit visual profiles** programmatically, then `save()`.
- **Render the current tag** of any player.
- **Force refreshes** for a player or all players.
- **Preview** a group's visual to a player.
- **Open the panel** for a player (respecting permissions).

## Next

- [API Overview](01-api-overview.md)
- [Custom Animations](03-custom-animations.md)
