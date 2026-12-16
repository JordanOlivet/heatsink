# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

Monorepo for **Heatsink**, performance mods for Minecraft 1.21.1 on Fabric, Java 21 (ADR-002): each takes off the game work that other mods repeat for nothing, found by profiling the Wildcrest modpack (the author's CurseForge instance; its roadmap R-5.5 and R-5.6). Mods that optimize the game's own code are to join them (ADR-011, "The game's own code" below). Two mods so far (ADR-001): `mods/render` (Heatsink: Render, `heatsink_render`, client only) and `mods/tick` (Heatsink: Tick, `heatsink_tick`). Each is a standalone Gradle build whose code lives in its `fabric` subproject; there is no root build. Both embed `mods/core` (Heatsink: Core, `heatsink_core`), a library mod that holds the patch machinery (ADR-020). License: LGPL-3.0-only, public repository (ADR-003).

Read first, in order: `docs/STATUS.md` (where the project stands), `docs/ROADMAP.md` (all the planned work, in order), `docs/adr/README.md` (the index of the ADRs, binding; open the ones the work touches), the plan of the subject in progress in `docs/plans/`.

## Commands

```powershell
uv run tools/check.py                    # from the repository root, the check: file sizes, ADR numbers, white space, roadmap, Python analysis, Core's version, the Java analysis and unit tests of Core, both mods and the worldgen probe (before each commit; CI runs it)
uv run tools/check.py --fix-whitespace   # repair what the white space step reports
uv run tools/check.py --update-baseline  # after a file listed in ratchet-baseline.txt shrank
cd mods\render
.\gradlew.bat build --no-daemon          # the jar: fabric\build\libs\heatsink_render-1.21.1-<version>.jar
.\gradlew.bat test --no-daemon           # unit tests only
.\gradlew.bat fabric:runClient           # dev client (run dir: fabric\runs\client)
```

A release (ADR-009): bump `version=` in `mods/<mod>/gradle.properties` and bring the mod's store page (`docs/listing/<mod>/`) to the release in a pull request, merge it, then push the tag `<mod>/v<version>` (`render/v0.1.0`): `.github/workflows/<mod>-release.yml` builds the jar and publishes it to Modrinth, CurseForge and a GitHub Release. Run it by hand from Actions to publish an existing tag again to a store that failed.

Python 3 goes through **uv** (`uv run <script>`).

## Test levels

| Level | Command | Runs in CI |
|-------|---------|------------|
| unit | `.\gradlew.bat test` in `mods\render` or `mods\tick` (JUnit 5), `.\gradlew.bat :core:test` in `mods\tick` for Core: the logic that needs no game. With `HEATSINK_MODS_DIR` naming a modpack's mods folder, each mod's `ShapesFitTargetModsTest` also holds its patches' shapes against the targeted mods' jars; skipped without it | yes, through the check (without the jars) |
| integration | absent: no run loads the targeted mods yet (R-3). The end-to-end run stands in: each patch applied writes `patched <mod> <version>: ...` to the game's log, and one left out a warning (ADR-007), so a run proves which applied | no |
| end-to-end | Wildcrest's play bench with the built jar in its `mods` folder (ADR-006): `python -I tools/bench/bench.py --bench play --machine A1 --state "<...>"` in the Wildcrest instance | no: it needs a window, a GPU and the modpack |

## Hot paths

Every patch is one: it replaces code that runs each frame, each tick or for each entity. The protocol is Wildcrest's play bench (ADR-006, its `docs/perf.md`): one game of a warm-up and three measured rounds in three scenes, the GPU in P0 (`GPU in P0` column `9/9`), before and after the patch's jar, back to back on the same machine; and the same bench with `--profile`, read with `tools/bench/profile.py`, for the patched code's share of its thread. What keeps a change depends on its depth (ADR-011, ADR-018): a narrow patch, the share the profile shows it removes, at least 0.3 % of its thread, its parity exact, the small patches of a release measured together in one profiled game before and after its jar, with no regression in the bench; a replaced algorithm or a rewrite, a gain in the bench beyond its noise, two games on each side.

## Architecture

- `mods/<mod>/fabric`: the mod. `src/main/resources/fabric.mod.json` and `<mod_id>.mixins.json` (package `io.lakio.heatsink.<mod>.mixin`, `required`, `defaultRequire: 1`); the values in `${...}` come from the mod's `gradle.properties` at `processResources`.
- `mods/core`: Heatsink: Core (ADR-020), plain Java without Loom: `Patch`, `Shape`, `PatchPlugin`, and as test fixtures the tests every mod runs on its patches. The mods' builds include it and embed its jar. Its public API only grows, and its version goes up before its code changes once a release embeds it (`tools/core_version.py`).
- A patch is a mixin into the targeted mod's class, its logic in plain classes beside it that unit tests reach without the game. Its journal names the targeted mod's versions it was written and verified against; it applies to any version whose code still fits (ADR-007).
- Each mod's mixin plugin (`HeatsinkRenderMixinPlugin`, `HeatsinkTickMixinPlugin`) is the table of its patches; Core's `PatchPlugin`, which it extends, applies a patch only where it fits (ADR-007): one `Patch` entry per mixin gives the targeted mod, the class, and what the patch rests on in the method, its start or a call (`Shape`), checked in the bytecode before the mixin applies; it logs each patch applied or left out. A new mixin gets its `Patch` entry, and names the same target in its annotations: `PatchesMatchMixinsTest` fails otherwise.
- Besides removing repeated work, Tick fixes another mod's code that a performance mod breaks, as BCLib's feature seed counter under C2ME's parallel workers (ADR-017).
- Render patches other mods' own methods; both mods patch other mods' mixin handlers merged into Minecraft's classes, through MixinSquared, which each embeds (ADR-008, ADR-021): such a `Patch` names the other mod's mixin class and handler, which its plugin reads, and its mixins take priority 1500 so the handlers are merged first. Tick also patches a mod's own method, as Render does (ADR-010): its `Patch` names the mod's class and method. Every injector has `require = 0`, its landing checked in `postApply`.
- A patch that needs another mod's value reads it by name (`ForeignField`, `ApoliPowers`), never through a compile dependency (ADR-007); when it cannot be read, the patch steps aside and the original code runs. Where the patched code runs thousands of times a tick, it reads the mod's merged members by `@Shadow` and prefers a `@Redirect` to an `@Inject` that returns early, its shapes naming every member it shadows (ADR-019). A `Patch` also holds the shapes of the mod's other classes its reasoning rests on (`alsoRestingOn`).
- A mixin on a mod's own method names its target as a string (`@Mixin(targets = ...)`, `remap = false`, `@Pseudo`); a mixin on a handler targets Minecraft's class and reaches the handler through MixinSquared, the calls it redirects named in intermediary (`remap = false`). Neither mod has a compile dependency on the targeted mods.
- The mods share Core's patch machinery only; another helper moves there when a second mod needs it (ADR-020).
- `tools/worldgen-probe`: a development mod, never released, its own Gradle build like a mod's (`.\gradlew.bat build` there; its unit tests run in the check). Added to a bench game with `--add-mod`, it writes each dimension's biome and placed feature order to `worldgen-probe/<dimension>.txt` at the server's start, and their digests to the log: two launches compared show whether the decoration's seeds can repeat (R-16). It also counts the height and column queries world generation asks, and logs how many repeat (R-13). And it counts the server thread's attribute reads, with what each read's owner holds of apoli's powers (R-21).

## The game's own code

Heatsink also optimizes the game's own code (ADR-011), in mods of their own, one per subsystem, apart from Render and Tick (ADR-015). The rules such a mod follows:

- The depth follows the profile: a narrow patch, then an algorithm replaced, then a subsystem rewritten. Sodium and Iris stay the base of chunk rendering and shaders (ADR-011).
- Parity with vanilla is strict by default; a departure is an option, off by default; a replaced algorithm or a rewrite is released with its differential tests, unit and in game (ADR-012).
- Only a computation that shares no state with the game leaves the render or the server thread (ADR-013).
- No incompatibility is declared with a performance mod. Where both patch one target, a measure says which applies: ours steps aside, or theirs is turned off through the mechanism that mod gives to other mods. A patch also steps aside, with a warning, where any other mod has taken its target, and has its switch in the mod's configuration file (ADR-014).
- It is played in Wildcrest first; the author decides when it goes to the stores (ADR-016).

## Departures from the global rules

- Static analysis of the Java code is Error Prone with seven rules as errors and its warnings off (ADR-004), as on Farfield and Krios.
- The bootstrap commits went straight to `main` (the user, 2026-12-07); every change after them goes through a branch and a pull request.

## Gotchas

- Loom fails `remapSourcesJar` on a project with no Java source: the builds make no sources jar.
- The shared CI workflow reads the jars from `<mod>/*/build/libs`: a mod's code stays in a subproject (`fabric`).
