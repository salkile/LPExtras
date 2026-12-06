# Integration Examples

Practical ways to integrate LPExtras with other plugins.

## 1. Render a player's tag in your plugin

```java
LPExtrasAPI api = LPExtrasAPI.get();
Player player = /* ... */;
Component tag = api.renderTag(player);
// use `tag` in your message, scoreboard, etc.
```

`renderTag` returns the tag with the gradient frozen at the current instant — suitable for one-off
display (scoreboards, action bars).

## 2. Use the animated tag in a scoreboard / TAB-like list

For a continuously animated tag in a list, use the **PlaceholderAPI** placeholders instead of
`renderTag` (which is a single frozen frame). See [Placeholders](../04-commands/03-placeholders.md).

## 3. Force a refresh after changing a profile

```java
LPExtrasAPI api = LPExtrasAPI.get();
VisualProfile vip = api.getOrCreateProfile("VIP");
// ... modify vip ...
api.save();      // persist visuals.yml and rebuild animations
api.refreshAll(); // ensure all players see the change
```

## 4. Preview a group's visual to a player

```java
LPExtrasAPI api = LPExtrasAPI.get();
api.preview(player, "VIP");
```

The player sees the group's visual for `preview-seconds` (default 15).

## 5. Open the panel for a player

```java
LPExtrasAPI api = LPExtrasAPI.get();
api.openPanel(player);
```

Respects the player's permissions — if they lack `lpextras.use`, nothing opens.

## 6. Get the active group

```java
LPExtrasAPI api = LPExtrasAPI.get();
String group = api.getActiveGroup(player);
if (group != null) {
    // the player currently shows this group's visual
}
```

## 7. Register a custom movement for your own effects

```java
LPExtrasAPI api = LPExtrasAPI.get();
api.registerMovement("MY_ORBIT", (phase, dist, f) -> {
    double a = phase * Math.PI * 2;
    f.sx = Math.cos(a) * dist;
    f.sz = Math.sin(a) * dist;
});
```

Then reference `MY_ORBIT` in an effect's configuration.

## 8. Integrate with LuckPerms

LPExtras already uses the LuckPerms API for all group/permission operations. If your plugin also
manipulates LuckPerms, changes to a group's prefix/weights are picked up by LPExtras automatically.
To force a visual refresh after your own LuckPerms changes, call `api.refreshAll()`.

## Next

- [API Overview](01-api-overview.md)
- [Placeholders](../04-commands/03-placeholders.md)
