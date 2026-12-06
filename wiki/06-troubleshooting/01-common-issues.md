# Common Issues

Solutions to the most common LPExtras problems.

## The tag is not showing

1. Confirm the visual engine is enabled: `visual.enabled: true` in `config.yml`.
2. Confirm the group has a visual profile with an active tag and effects.
3. Check the group's **selection**: `group-selection` (`HIGHEST_WEIGHT` or `PRIMARY`). The active
   group must have an active visual profile.
4. Confirm `nametag.mode` is not `OFF` if you expect a tag above the head.
5. Run `elp debug selftest` and check for failures.

## The tag flickers or jumps

This was a known glitch in **1.1.0**, fixed in **1.1.1**. Each position packet caused a visible
"hop". If you are on 1.1.1+, this should not happen. Confirm you are running the latest version and
restart the server (do not just `/reload`).

## The vanilla name reappears (REPLACE mode)

`REPLACE` uses the main scoreboard. Plugins that move the player to another team (TAB nametags, clan
plugins, minigames) "steal" the player from the `lpx_hide` team and the vanilla name reappears.
**Switch to `ABOVE`** mode.

## Effects disappeared after updating to 1.1.0

The particle system was **removed in 1.1.0**. All effects now use native display entities. On first
start, `PARTICLE` effects are converted automatically:

- `SNOWFALL` is converted to `❄` + `FALL`.
- Backups are saved as `visuals-backup-1.0.yml` and `presets-backup-1.0.yml`.

To restore a look, add a **Symbol** (`✦`, `✧`, `●`, `❄`) with a movement.

## Tag follows the player on teleport (old behavior)

This happened up to **1.0.x** (the tag followed the player by teleport). Since **1.1.0** the tag is
**rigidly attached** to the head (client-side mount). If you disabled `client-mount`, the tag follows
by teleport — re-enable `client-mount: true` for rigid follow.

## Migration between versions

When updating across a major version, LPExtras migrates configs automatically:

- **1.0.x → 1.1.0:** particle effects are removed and `SNOWFALL` is converted to `❄` + `FALL`.
  Backups are saved as `visuals-backup-1.0.yml` / `presets-backup-1.0.yml`.
- Always **restart** after updating rather than using `/reload` on a first install or major update.

## Visual mobs are not showing

1. Confirm `visual.mobs.enabled: true` and `visual.mobs.packets: true`.
2. Confirm the mob packets are available on your Paper version (the self-test checks this).
3. Check `mobs.max-per-player` — you may have hit the cap.
4. Confirm the mob exists in your version's catalog (82 on 1.21.1, 90 on 26.3).

## Chat is not formatted

- If you use another chat plugin, disable `chat.enabled` and use `%lpextras_tag_chat%` in that
  plugin's format.
- Confirm `chat.enabled: true` and the group has a tag.

## TAB list is not animated

- Without the TAB plugin, confirm `tablist.enabled: true`.
- With the TAB plugin, use the `%lpextras_tag%` / `%lpextras_name%` placeholders in TAB's config
  (see [Placeholders](../04-commands/03-placeholders.md)).

## Next

- [Compatibility Problems](02-compatibility.md)
- [Debugging](03-debugging.md)
