# ADR-009 — Versioning and release: SemVer per mod, tags per mod, published by CI

**Date**: 2026-12-07 · **Status**: accepted

- Each mod versions on its own (SemVer) in its `mods/<mod>/gradle.properties`. MAJOR also covers a patch dropped or a supported Minecraft version left; MINOR, a patch added; PATCH, a patch fixed. The Minecraft version lives in the jar's name and metadata only: `heatsink_render-1.21.1-0.1.0.jar`.
- Tags carry the mod: `render/v0.1.0`, `tick/v0.1.0`. A tag drives the release: `.github/workflows/<mod>-release.yml` calls `JordanOlivet/ci-workflows`' `publish-mod.yml@v1`, as Krios does, which checks the tag against `version=`, builds the jar at that version, writes the changelog from the commits under `mods/<mod>` since the mod's previous tag, publishes to Modrinth and CurseForge and makes the GitHub Release. A tag with `-alpha.N` publishes as alpha, `-beta.N` or `-rc.N` as beta, none as a release.
- The project ids are repository variables (`RENDER_MODRINTH_ID`, `RENDER_CURSEFORGE_ID`, `TICK_MODRINTH_ID`, `TICK_CURSEFORGE_ID`), the store tokens repository secrets (`MODRINTH_TOKEN`, `CURSEFORGE_TOKEN`). A workflow run by hand publishes an existing tag again to the stores ticked.
- The store pages' texts stay by hand (`docs/listing/`): a release brings its mod's page to what the release does, in the pull request before the tag.
