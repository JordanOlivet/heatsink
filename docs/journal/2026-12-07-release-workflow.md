# 2026-12-07 — R-4.3: the release workflow

## Plan

Goal: publish Heatsink: Render and Heatsink: Tick 0.1.0 to Modrinth, CurseForge and GitHub from a tag, as Krios does. Validated by the user on 2026-12-07: a full release (no pre-release label), the project ids set as repository variables by Claude, the store tokens set as secrets by the user.

Approach: one caller workflow per mod (`render-release.yml`, `tick-release.yml`), on Krios's `core-release.yml`, calling `JordanOlivet/ci-workflows`' `publish-mod.yml@v1`: it checks the tag against `version=`, builds the jar at that version, writes the changelog from the commits under the mod's folder, publishes with mc-publish and makes the GitHub Release. ADR-009 records the versioning and the tags. Before the tags, Tick's store page is brought to what 0.1.0 does.

Risks: a release cannot be taken back from the stores once published (a version can be deleted, not unpublished from the players who got it); the workflow is first run by the real tags.

## Done

- The repository variables `RENDER_MODRINTH_ID`, `RENDER_CURSEFORGE_ID`, `TICK_MODRINTH_ID`, `TICK_CURSEFORGE_ID` set with `gh variable set`; the secrets `MODRINTH_TOKEN` and `CURSEFORGE_TOKEN` set by the user (`gh secret list` shows both).
- The two workflows, ADR-009, the release steps in `CLAUDE.md`, Tick's summary and description for 0.1.0 (its store pages still show the earlier text until the user pastes the new one).

## Not verified

- The workflows run: they run on the tags, after this pull request is merged.
