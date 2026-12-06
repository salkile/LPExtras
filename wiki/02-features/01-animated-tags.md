# Animated Tags

The animated tag is the core feature of LPExtras: the group's prefix is rendered as a live,
animated tag above the player's head, in chat and in the TAB list.

## How it works

- The tag is rendered from the **group's visual profile** (`visuals.yml`), which defines the
  gradient, the tag text and the attached effects.
- The same animation runs on the **same clock** for the head tag, chat and TAB list, so the three
  stay synchronized.
- Tags are rendered server-side through **scoreboard teams** and **display entities** — no resource
  pack, no client mod.

## Tag modes

The `nametag.mode` setting in `config.yml` controls how the tag interacts with the vanilla name:

| Mode | Behavior | When to use |
|---|---|---|
| `ABOVE` (default) | The animated tag sits **above** the vanilla name. The vanilla name is untouched. | Almost always. Most compatible with TAB, nametag plugins, scoreboard teams, ViaVersion. |
| `REPLACE` | Hides the vanilla name (scoreboard team with an invisible nametag) and shows `tag + name` animated. | Cleanest look when **no** other plugin touches nametags/teams. |
| `OFF` | No tag above the head; only effects (items/blocks/symbols). | When another plugin already draws the nametag and you only want effects. |

> **`REPLACE` caveat:** it uses the main scoreboard. Plugins that put the player in another team
> (TAB nametags, clan plugins, minigames) will "steal" the player from the `lpx_hide` team and the
> vanilla name reappears. In that case, use `ABOVE`.

## Rigid follow

By default (`client-mount: true`), the tag and effects are **mounted on the player client-side** like
a vanilla nametag: no delay, sway or oscillation, even while flying or running. The entities remain
free on the server, so inter-world teleports, portals and `/tp` from other plugins are **not**
affected.

## Show own tag

`show-own: false` by default — the player does not see their own tag in third person. Set it to
`true` to preview your own setup.

## Hide when sneaking

`hide-when-sneaking: true` hides the tag while the player is crouching.

## Next

- [Gradients](02-gradients.md)
- [Main Configuration](../03-configuration/01-main.md)
