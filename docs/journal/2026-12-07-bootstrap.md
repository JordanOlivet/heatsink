# 2026-12-07 — Bootstrap

## Plan

Goal: a repository for the performance mods the Wildcrest modpack needs (its roadmap, R-5.5 and R-5.6), on the common process rules from its first commit, with the structure of Farfield and Krios.

Settled with the user before writing anything:

- One monorepo, two mods (ADR-001): Heatsink: Render and Heatsink: Tick. The name was chosen for a tech theme, after a search on Modrinth found no mod of that name (Whetstones, Create: Ballast, Overclock and Capacitor exist).
- Fabric 1.21.1 only (ADR-002).
- LGPL-3.0-only, public on GitHub, merge by rebase only (ADR-003).
- The first commits go straight to `main`; each patch after them goes through a branch and a pull request.

Approach: each mod a Gradle build (Loom 1.8, Gradle 8.10, the wrapper of Krios's mods) with a `fabric` subproject, an empty mixin configuration that requires its injections, Error Prone in the compilation; the check script and the ruff configuration taken from Krios; CI through the shared workflow; the docs (CLAUDE.md, ADRs, status, roadmap, this journal).

Test levels: unit tests (JUnit 5) in each mod for the logic that needs no game; no integration level yet (R-3), the end-to-end proof is Wildcrest's play bench (ADR-006).

Risks: the shared CI workflow expects the jars under `<mod>/*/build/libs`, hence the `fabric` subproject.

## Done

- Both mods build with `gradlew build`: `heatsink_render-1.21.1-0.1.0.jar` and `heatsink_tick-1.21.1-0.1.0.jar`, each holding `fabric.mod.json`, its mixin configuration and the license files (`LICENSE`, `COPYING`). The sources jar was left out: Loom fails to remap one with no source.
- First tried with the mod at the root of its build: the shared workflow would not have found the jar, so the code moved to a `fabric` subproject.
- `uv run tools/check.py`: 7 steps passed. Each step was seen failing once, on planted faults removed afterwards: a Python file of 601 lines (file sizes), a second ADR numbered 006 (ADR numbers), a trailing space (white space), a `catch` with an empty block in Render (`[EmptyCatch]` from Error Prone, the compilation failed).

## Not verified

- The jars in a game: they hold no patch yet, and adding them to Wildcrest changes its bench's template fingerprint. The first patch (R-1) runs them in Wildcrest's play bench.

## CI

- The first push ran `.github/workflows/ci.yml` (run 47881575206): both builds passed, and the check passed in Render's job (`check: 7 steps passed`).
- The repository was created public on GitHub (`JordanOlivet/heatsink`) and set to merge by rebase only, the branch deleted after the merge.
