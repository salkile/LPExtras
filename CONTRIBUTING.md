# Contributing to LPExtras

Thanks for your interest in improving LPExtras! Contributions of code, tests, documentation and
compatibility reports are all welcome.

## Ways to contribute

- **Report bugs** — open an issue with the [Bug Report](https://github.com/salkile/LPExtras/issues/new) template.
- **Suggest features** — open an issue or discussion with the [Feature Request](https://github.com/salkile/LPExtras/issues/new) template.
- **Improve documentation** — the Wiki and `docs/` guides.
- **Submit code** — fix a bug or add a feature via a pull request.

## Prerequisites

- **JDK 21** (to build). Paper ≥ 26.1 requires Java 25 for testing on those versions.
- **Maven 3.9+**.

## Setting up the environment

1. **Fork** the repository and clone your fork.
2. **Build** the project:

   ```bash
   mvn -DskipTests package
   ```

   The jar is produced at `target/LPExtras-<version>.jar`.

3. **Test on a Paper server.** Place the built jar and LuckPerms in a Paper server's `plugins/`
   folder and start the server. Run the self-test from the console:

   ```bash
   elp debug selftest
   ```

## Building

```bash
mvn -DskipTests package
```

To validate binary compatibility against a specific Paper API version:

```bash
java tools/BinaryCompatCheck.java target/LPExtras-<version>.jar "<paper-api classpath>"
```

## Code standards

- **Java 21**, matching the existing style.
- Keep changes **focused** and **small** — one feature or fix per pull request.
- Preserve **Paper 1.21 → 26.3 compatibility**. Do not introduce Paper-only APIs without a
  reflection-based fallback, and do not break the version bridge.
- Preserve the **visual design and interaction style** of the panels.
- **Do not** add unnecessary dependencies.
- **Do not** leave code incomplete or with compilation errors.
- **Always** update the documentation when you change behavior.

## Commit organization

- Use clear, conventional commit messages. Suggested prefixes:
  - `feat:` — a new feature.
  - `fix:` — a bug fix.
  - `docs:` — documentation only.
  - `refactor:` — structural changes without behavior change.
  - `test:` — tests.
  - `chore:` — build, tooling, maintenance.

## Opening a pull request

1. Create a branch with a descriptive name (e.g. `fix/mob-search` or `feat/custom-movement`).
2. Make your changes, build, and run the self-test.
3. Verify the build passes: `mvn -DskipTests package`.
4. Open a pull request using the **Pull Request Template**.

## Reporting issues

When reporting a bug, include:

- The problem description.
- Steps to reproduce.
- Expected vs. actual behavior.
- Minecraft version, Paper version, LPExtras version, LuckPerms version.
- Any relevant plugins and log excerpts.

Use the issue templates to provide this information up front.

## Review process

- A maintainer will review your pull request.
- Keep the discussion focused; be open to feedback.
- Once approved and tests pass, the change will be merged.

Thank you for helping make LPExtras better.
