# Placeholders

LPExtras registers **PlaceholderAPI** placeholders when PlaceholderAPI is installed
(`compatibility.placeholderapi: true`). These let you use LPExtras tags inside other plugins —
especially the TAB list and chat plugins.

## Available placeholders

| Placeholder | Description |
|---|---|
| `%lpextras_tag%` | Animated tag (current frame, hex codes) — made for TAB/scoreboards: the frame is rounded to the nearest animation frame. |
| `%lpextras_tag_chat%` | Tag at the exact animation clock frame (for chat plugins). |
| `%lpextras_tag_mm%` | Tag in MiniMessage. |
| `%lpextras_tag_plain%` | Tag text without colors. |
| `%lpextras_name%` | Tag + name formatted (without visual: just the name). |
| `%lpextras_group%` | The group whose visual is currently active. |
| `%lpextras_color%` | The current cycle color (hex). |
| `%lpextras_mode%` | The current gradient type. |

> **Note:** `%lpextras_name%` returns the plain name when there is no visual, so the player does not
> disappear from the TAB list.

## Using with the TAB plugin

LPExtras detects TAB automatically. To show the animated tag inside TAB, use the placeholders (TAB
requires PlaceholderAPI):

**`plugins/TAB/config.yml`** — set a fast refresh interval for the LPExtras placeholders (value in
ms, multiple of 50):

```yaml
placeholder-refresh-intervals:
  default-refresh-interval: 500
  "%lpextras_tag%": 50
  "%lpextras_name%": 50
```

Use `50` (the minimum). LPExtras rounds each frame to multiples of 50 ms, so at 50 every frame stays
on screen the same amount of time. With 100, frames alternate between 100 and 200 ms and the
animation appears stuck.

LPExtras also rate-limits: the color cycle is divided into `tablist.frames-per-cycle` frames
(default 20, max 10 per second), and the placeholder text only changes when the frame changes. TAB
only sends a packet when the text changes, so there are no wasted updates or flicker.

### Option A — tag above the head by LPExtras, TAB handles the list

In LPExtras use `visual.nametag.mode: ABOVE` (with effects). In TAB:

```yaml
_DEFAULT_:
  tabprefix: ""
  customtabname: "%lpextras_name%"
  tagprefix: ""
  tagsuffix: ""
```

### Option B — tag in the same line as the name (TAB nametag)

In LPExtras use `visual.nametag.mode: "OFF"` (item/block/symbol effects continue). In TAB:

```yaml
_DEFAULT_:
  tabprefix: ""
  customtabname: "%lpextras_name%"
  tagprefix: "%lpextras_tag% "
  tagsuffix: ""
```

## Using with chat plugins

If you disable `chat.enabled` (because you use another chat plugin), use `%lpextras_tag_chat%` in
that plugin's format to get the animated tag.

## Next

- [Commands Reference](01-commands.md)
- [Integrations](../02-features/../05-developers/04-integration-examples.md)
