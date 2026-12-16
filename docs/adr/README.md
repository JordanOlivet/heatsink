# Architecture Decision Records

One file per structuring decision, `NNN-title.md`. This index has one line per decision. Decisions are **binding**. A decision file is never rewritten: a new decision amends or supersedes it, and this index marks the old one.

- **Status** says whether a decision still holds: `active`, or `superseded by NNN`; "amended by" names the later decisions that change a part of it.
- A file is one line per paragraph and per list item, with no hard wrap.
- To add a decision: take the next free number on your branch, write the file, add its line here, and mark the decisions it amends or supersedes. The check fails when two files share a number.

| ADR | Decision | Date | Status |
|-----|----------|------|--------|
| [001](001-monorepo-of-fabric-mods.md) | Monorepo of Fabric mods, one Gradle build each | 2026-12-07 | active, amended by 015, 020 |
| [002](002-minecraft-1-21-1-fabric-java-21.md) | Minecraft 1.21.1, Fabric only, Java 21 | 2026-12-07 | active, amended by 007 |
| [003](003-license.md) | License: LGPL-3.0-only, public repository | 2026-12-07 | active |
| [004](004-the-check.md) | The check: ratchet, Error Prone, ruff, no layout formatter | 2026-12-07 | active |
| [005](005-ci.md) | CI: thin callers of the shared Gradle workflow | 2026-12-07 | active |
| [006](006-measured-in-wildcrest.md) | Every patch is measured in Wildcrest's play bench | 2026-12-07 | active, amended by 011 |
| [007](007-a-patch-applies-where-it-fits.md) | A patch applies where it fits, whatever the targeted mod's version | 2026-12-07 | active, amended by 008, 014, 019, 020 |
| [008](008-mixinsquared-for-other-mods-handlers.md) | MixinSquared, inside Tick's jar, to patch other mods' mixin handlers | 2026-12-07 | active, amended by 010, 019, 020, 021 |
| [009](009-versioning-and-release.md) | Versioning and release: SemVer per mod, tags per mod, published by CI | 2026-12-07 | active, amended by 016, 020 |
| [010](010-tick-patches-a-mods-own-method-too.md) | Tick patches a mod's own method too, its injector not required | 2026-12-07 | active, amended by 020 |
| [011](011-the-games-own-code-as-deep-as-a-profile-justifies.md) | Heatsink also optimizes the game's own code, as deep as a profile justifies | 2026-12-09 | active, amended by 018 |
| [012](012-parity-with-vanilla-strict-by-default.md) | Parity with vanilla, strict by default | 2026-12-09 | active |
| [013](013-threads-pure-computations-only.md) | Threads: pure computations off the main threads, the parallel tick apart | 2026-12-09 | active |
| [014](014-living-with-the-performance-mods.md) | Living with the performance mods: both installed, patch by patch | 2026-12-09 | active |
| [015](015-one-mod-per-subsystem.md) | One mod per subsystem of the game; Render and Tick keep their promise | 2026-12-09 | active, amended by 017 |
| [016](016-a-new-mod-is-played-in-wildcrest-first.md) | A new mod is played in Wildcrest first; the author decides when it goes to the stores | 2026-12-09 | active |
| [017](017-tick-fixes-what-a-performance-mod-breaks.md) | Tick also fixes another mod's code that a performance mod breaks | 2026-12-14 | active |
| [018](018-small-narrow-patches-count-together.md) | Small narrow patches count, and are measured together | 2026-12-14 | active |
| [019](019-hot-handlers-read-a-mod-directly.md) | A hot patch reads the targeted mod directly, not through a method handle or an early return | 2026-12-15 | active |
| [020](020-heatsink-core-embedded.md) | Heatsink: Core, the patch machinery once, embedded in each mod's jar | 2026-12-16 | active, amended by 021 |
| [021](021-render-embeds-mixinsquared.md) | Render embeds MixinSquared too, for the handlers merged on the client | 2026-12-16 | active |
