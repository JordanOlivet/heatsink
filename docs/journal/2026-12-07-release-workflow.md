# 2026-12-07 — R-4.3: the release workflow

## Plan

Goal: publish Heatsink: Render and Heatsink: Tick 0.1.0 to Modrinth, CurseForge and GitHub from a tag, as Krios does. Validated by the user on 2026-12-07: a full release (no pre-release label), the project ids set as repository variables by Claude, the store tokens set as secrets by the user.

Approach: one caller workflow per mod (`render-release.yml`, `tick-release.yml`), on Krios's `core-release.yml`, calling `JordanOlivet/ci-workflows`' `publish-mod.yml@v1`: it checks the tag against `version=`, builds the jar at that version, writes the changelog from the commits under the mod's folder, publishes with mc-publish and makes the GitHub Release. ADR-009 records the versioning and the tags. Before the tags, Tick's store page is brought to what 0.1.0 does.

Risks: a release cannot be taken back from the stores once published (a version can be deleted, not unpublished from the players who got it); the workflow is first run by the real tags.

## Done

- The repository variables `RENDER_MODRINTH_ID`, `RENDER_CURSEFORGE_ID`, `TICK_MODRINTH_ID`, `TICK_CURSEFORGE_ID` set with `gh variable set`; the secrets `MODRINTH_TOKEN` and `CURSEFORGE_TOKEN` set by the user (`gh secret list` shows both).
- The two workflows, ADR-009, the release steps in `CLAUDE.md`, Tick's summary and description for 0.1.0 (its store pages still show the earlier text until the user pastes the new one).

## Review

A review by an agent without this session's context found no bug in the workflows against the shared workflow's `v1` (tag prefix, version check, `-Pversion` reaching the jar and its metadata, the artifact path against the `files` glob, dispatch, permissions, no dependency mc-publish would declare), and:

- Tick's bundled MixinSquared 0.3.4 had never run: every game had loaded another mod's 0.3.5-beta.2. Verified: a game with only Fabric API, Extra Spell Attributes, Origins, Spell Engine and what they require (Tick the only MixinSquared provider, `mixinsquared 0.3.4` in the log) logged both patches applied, created a world and ran its scenario to its end. Extra Spell Attributes needs Spell Engine without declaring it.
- R-4 was ticked as verified before the workflows ran: back to in progress until the tags publish.
- Tick's page: the measure now gives its conditions (single player, Render installed in both, one game and two rounds of another), the places without a measurable gain, and the cost for creatures whose powers do change an attribute; it no longer says in which order Extra Spell Attributes checks.
- Stale lines: the listing README and the repository's README still spoke of Tick as unreleased; R-1.4 and R-2.5 said GitHub only.
- The license files inside the jars were named after the mod's name, whose ": " stops them extracting on Windows: named after the mod id now.
- Left as it is: the first changelogs list the commits under each mod's folder, fixes to code never released included; the store versions' changelogs can be edited afterwards.

- GitHub refused both workflow files on the branch's push ("a workflow file issue"): their first line, `name: Heatsink: Render Release`, held a colon followed by a space, which YAML reads as a mapping. Quoted; both files, and `ci.yml`, parse with PyYAML.

## Released

- `render/v0.1.0` and `tick/v0.1.0` pushed on `main` at `acf9a73`, after its CI passed. Both release runs succeeded: the jar built at 0.1.0, `Successfully published the assets to CurseForge, Modrinth` in each publish job, and the GitHub Releases `Heatsink: Render 0.1.0` and `Heatsink: Tick 0.1.0`, not pre-releases, each with its jar (`heatsink_render-1.21.1-0.1.0.jar`, `heatsink_tick-1.21.1-0.1.0.jar`).

## Not verified

- The versions as the stores show them: Modrinth's public API answers 404 for both projects until their first review, and CurseForge reviews a project's first file.
