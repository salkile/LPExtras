# First Steps

Get a visible animated tag in about five minutes.

## Prerequisites

You have installed LPExtras and LuckPerms on a Paper server. See [Installation](01-installation.md).

## Apply a preset

1. **OP yourself** and open the panel:

   ```
   /elp
   ```

2. Go to **Visual →** pick a group (for example, your default group).

3. Open the group's visual editor and click **★ Apply preset**.

4. Choose a preset — **Sword Sweep** is a good first choice (a sword that sweeps across the tag).

5. Click **◉ Preview**. The animated tag appears in front of you for 15 seconds.

## What you should see

- The tag appears **above your head** with a running gradient and the sweep animation.
- In chat, your messages are prefixed with the **same animated tag**.
- In the **TAB list**, your name shows the same tag (if `tablist` is enabled in `config.yml`).

All three — head tag, chat and TAB — run the **same animation on the same clock**, so they stay
synchronized.

## Verify with the self-test

From the console:

```bash
elp debug selftest
```

A passing self-test confirms gradients, movements, the panel, effects, LuckPerms, the engine and the
mobs system are all working on your Paper version.

## Next steps

- [Animated Tags](../02-features/01-animated-tags.md) — how tags are rendered and configured.
- [Gradients](../02-features/02-gradients.md) — the 9 gradient modes.
- [Visual Effects](../02-features/03-visual-effects.md) — items, blocks and symbols.
- [Main Configuration](../03-configuration/01-main.md) — tune the engine.
