# AGENTS.md — LPExtras

Guidance for AI coding agents (and contributors) working on the LPExtras repository.

## What is LPExtras

LPExtras is a **visual and administrative extension for LuckPerms** that runs on **Paper** servers.
It renders animated group tags (above the head, in chat, in the TAB list), continuous gradients,
display-entity effects and visual mobs, and provides a native admin panel (`/elp`). It does **not**
replace LuckPerms — all group/permission operations go through the official LuckPerms API.

A **single jar** supports **Paper 1.21 → 26.3** via a reflection-based version bridge.

**Developed by tybakk (salkile).** MIT licensed.

## Tech stack

- **Java 21** (bytecode target; Paper ≥ 26.1 runs on Java 25).
- **Maven** build (`pom.xml`).
- **Paper API** (`io.papermc.paper:paper-api`, provided scope).
- **LuckPerms API** (`net.luckperms:api`, provided).
- **PlaceholderAPI** (optional, provided).
- Native **Paper Dialogs** (1.21.7+) with chest-menu fallback.
- Reflection-based **NMS packet bridge** for mobs and position sync.

## Directory structure

```
LPExtras/
├── pom.xml                       Maven build
├── README.md                     Project README (English)
├── CHANGELOG.md                  Version history
├── CONTRIBUTING.md / CODE_OF_CONDUCT.md / SECURITY.md / SUPPORT.md
├── AGENTS.md                     This file
├── assets/                       Logo and screenshots
├── docs/                         Portuguese guides (01–15)
├── wiki/                         English Wiki (getting started, features, config, …)
├── tools/
│   └── BinaryCompatCheck.java    Binary compatibility verifier (Java 25)
├── .github/
│   ├── ISSUE_TEMPLATE/           Bug, feature, compatibility, docs, question templates
│   ├── PULL_REQUEST_TEMPLATE.md
│   ├── DISCUSSION_TEMPLATE/      Community discussion templates
│   └── workflows/                GitHub Actions (build, compatibility, release)
├── src/
│   ├── main/
│   │   ├── java/dev/lpextras/
│   │   │   ├── LPExtrasPlugin.java   Entry point
│   │   │   ├── Settings.java         Config parsing (config.yml)
│   │   │   ├── api/                  Public API (LPExtrasAPI, MovementFunction)
│   │   │   ├── command/              /elp command + self-tests (ElpCommand, SelfTest, MobTest, …)
│   │   │   ├── engine/               Animation engine, Rig, Anchors, NMS packets, mobs, ClientMount
│   │   │   ├── visual/               Effect/mob specs, catalog, gradients, movements, profiles
│   │   │   ├── menu/                 Native Dialog + chest menus (Panel, DialogRenderer, ChestRenderer)
│   │   │   ├── hook/                 PlaceholderAPI hooks
│   │   │   ├── listener/             Player events
│   │   │   ├── lp/                   LuckPerms service wrapper
│   │   │   └── util/                 Text, Msg, Sched, Durations
│   │   └── resources/
│   │       ├── plugin.yml
│   │       ├── config.yml
│   │       ├── visuals.yml
│   │       └── presets.yml
│   └── test/java/dev/lpextras/       JUnit 5 unit tests (pure logic: durations, text, gradients, movements)
```

## Building

```bash
mvn verify
```

Requires **JDK 21** and **Maven 3.9+**. `verify` compiles, runs the unit tests and produces the jar
at `target/LPExtras-<version>.jar`. Use `-DskipTests` only when you need a compile without tests.

To validate binary compatibility against a Paper API version (requires JDK 25 and the API
classpath):

```bash
java tools/BinaryCompatCheck.java target/LPExtras-<version>.jar "<paper-api classpath>"
```

## Running tests

There are **two layers** of testing:

1. **Unit tests (JUnit 5, run in CI via `mvn verify`).** Cover the pure logic that does not need a
   server: `Durations` parsing/formatting, `Text` (MiniMessage/colors), the gradient engine
   (`TagRenderer`/`TagStyle`/`GradientMode`), the movement engine (`Movements`) and `MobSpec` parsing.
   Run locally with `mvn test`.

2. **Runtime self-tests** executed on a real Paper server, which exercise the parts that need a live
   server:

   ```bash
   elp debug selftest
   ```

   Run from the server console. It exercises gradients, movements, utilities, the panel, effects,
   LuckPerms, the Gradient Studio, the mob system (catalog, packets, position sync, spawn,
   **selection flow**) and the animation engine. A passing self-test is the primary acceptance check
   for server-dependent behavior.

To test on a server: place `LPExtras-<version>.jar` and LuckPerms in `plugins/`, start Paper, and
run the self-test (e.g. via RCON or console).

## Code conventions

- Match the existing Java 21 style and package layout.
- Keep changes **focused and small** — one feature or fix per pull request.
- Preserve the **visual design and interaction style** of the panels (MiniMessage, panel API).
- Use the existing utility classes (`Text`, `Msg`, `Sched`) rather than inline ad-hoc code.
- Keep the panel system (`gui/Panel`) as the single source for menus — add inputs/buttons via the
  `Panel` builder API.

## Compatibility rules (critical)

- **Never break the Paper 1.21 → 26.3 bridge.** The NMS packet layer is resolved by reflection at
  startup with fallbacks. Do not hard-code version-specific classes without a reflection fallback.
- **Do not introduce Paper-only APIs** (Dialogs, registry events, `AsyncChatEvent`) without a
  reflection-based detection + fallback (see `PanelService.detectDialogs()`).
- **Do not remove existing compatibility** without explicit authorization.
- **Do not invent APIs or compatibility claims.** Verify against the actual code before documenting
  a feature or version.
- **Do not add unnecessary dependencies.** Keep the dependency set minimal.
- **Do not leave code incomplete or with compilation errors.** Always build successfully.

## Working with the LuckPerms API

- All group/permission/prefix operations go through `LPService` / the LuckPerms API. There is no
  second permission system.
- Prefixes and weights are read from LuckPerms; LPExtras only renders them.
- When changing how a profile is selected, respect `group-selection` (`HIGHEST_WEIGHT` / `PRIMARY`).

## Adding features

1. Understand the existing flow and its dependencies before modifying anything.
2. Add/adjust the relevant `visual/` spec classes (effects, gradients, movements, mobs).
3. If it needs a UI, add it through the `gui/Panel` builder API in the appropriate `menu/` class,
   with both Dialog and chest-menu rendering (the `Panel` abstraction handles both).
4. If it needs packets, add it to the reflection-based bridge (`engine/MobPackets` style) with a
   version fallback.
5. Add or extend the self-test (`command/SelfTest` / `MobTest` / `StudioTest`) to cover the new
   behavior.
6. Update the documentation (`wiki/` and/or `docs/`) and the `CHANGELOG.md`.

## Fixing bugs

1. Reproduce and diagnose the **root cause** — do not apply temporary workarounds.
2. Fix the source of the problem, not just the symptom.
3. Add a self-test that would have caught the bug.
4. Rebuild and run `elp debug selftest` on a real Paper server to verify.
5. Update the documentation and `CHANGELOG.md`.

## Updating documentation

- The **Wiki** (`wiki/`) is the primary English documentation; the **`docs/`** folder holds the
  Portuguese guides.
- Keep both in sync when behavior changes.
- Update `README.md` and `CHANGELOG.md` when releasing.
- Verify internal links resolve.

## Important rules

- **Do not modify functionality** without understanding its dependencies.
- **Do not remove existing compatibility** without authorization.
- **Do not invent APIs** or compatibility claims.
- **Do not introduce unnecessary dependencies.**
- **Do not leave code incomplete.**
- **Do not ignore compilation errors.**
- **Always test changes** (build + self-test).
- **Update documentation** when necessary.
- Do not reference EgoCraft or unrelated old brands. Credit the developer as **tybakk (salkile)**.
