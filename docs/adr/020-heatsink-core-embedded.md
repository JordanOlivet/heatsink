# ADR-020 — Heatsink: Core, the patch machinery once, embedded in each mod's jar

**Date**: 2026-12-16 · **Status**: accepted · **Amends**: ADR-001, ADR-007, ADR-008, ADR-009 and ADR-010

Render and Tick each had their own `Patch` and mixin plugin, and only Tick's held the start of the code a patch was written against, the other methods it rests on, and the check that its injectors landed. Four patches of R-23 are Render's and need them, and the mods ADR-015 foresees would each copy them again.

**Heatsink: Core** (`heatsink_core`, `mods/core`) holds that machinery: `Patch`, `Shape`, `PatchPlugin`, which a mod's own mixin plugin extends with the table of its patches, and, as test fixtures, the tests each mod runs on its patches (`PatchesMatchMixins`, `ShapesFitTargetMods`). It names no Minecraft class, so it is a plain Java build, without Loom, and has nothing to remap.

- **It is a Fabric mod embedded in each mod's jar** (Loom's `include`), never a file of its own: a player installs nothing more. The other mods' builds take it from its directory (`includeBuild('../core')`). It has no Gradle wrapper and no release; the check tests it through Tick's build.
- **Fabric loads one Core**, the newest version among the installed mods' jars. So:
  - Its public API only grows. A mod built with Core 0.1.0 runs on every later Core: nothing it can call is removed or changes meaning.
  - A mod depends on the version it embeds or a later one (`"heatsink_core": ">=..."`, written by the build).
  - Its code does not change under a version a release already embeds: `version=` in `mods/core/gradle.properties` goes up first. `tools/core_version.py`, a step of the check, compares it with the mods' tags: the same version with the same content, or a higher one. The release workflows run it again before they publish, since CI's clones have no tags.
  - Its version is its own file's, whatever version a release builds the mod with (`-Pversion`, which Gradle passes on to an included build).
- **The rules of Tick's patches are every mod's**: each patch holds a shape of the code its reasoning rests on, its injectors are not required (`require = 0`, held by a shared test), and the plugin checks that they landed. Render's two patches follow them now: where another mod changed the patched call, the patch is left out with a warning, when it stopped the game at start before (ADR-010 had kept that for Render).
- **A shape is the method's start, or a call alone** (`Shape.calling`). Render's two patches give a class lookup its kept answer, the same wherever the method makes it: they rest on that call only. Held to the method's start, the one of FancyMenu would have been lost on its 3.9, which tests an option before the lookup.
- **MixinSquared stays in the jar of the mod that uses it** (Tick), since Core itself calls nothing of it.
- **The stores are told nothing of Core**: each mod's metadata has the publisher ignore it (`custom.mc-publish.dependencies`), since it has no project there. A mod's changelog counts Core's commits with its own (ADR-009 counted the mod's folder alone).

A helper moves into Core when a second mod needs it, not before (`OwnerMemo`, `KeptMethod`, `ClassAnswers` stay Tick's).

Rejected:

- Core as a project of its own on the stores, a dependency to install: two pages and a third release to keep in step, for a mod that does nothing alone. Its id and its version make the move possible without touching the patches, if other authors come to use it.
- The machinery copied into Render: a third copy would come with the next mod.
- Render's four patches in Tick, which has the machinery: ADR-001 splits the mods by side, so that removing a jar removes that side's patches.
