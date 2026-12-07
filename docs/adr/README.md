# Architecture Decision Records

One file per structuring decision, `NNN-title.md`. This index has one line per decision. Decisions are **binding**. A decision file is never rewritten: a new decision amends or supersedes it, and this index marks the old one.

- **Status** says whether a decision still holds: `active`, or `superseded by NNN`; "amended by" names the later decisions that change a part of it.
- A file is one line per paragraph and per list item, with no hard wrap.
- To add a decision: take the next free number on your branch, write the file, add its line here, and mark the decisions it amends or supersedes. The check fails when two files share a number.

| ADR | Decision | Date | Status |
|-----|----------|------|--------|
| [001](001-monorepo-of-fabric-mods.md) | Monorepo of Fabric mods, one Gradle build each | 2026-12-07 | active |
| [002](002-minecraft-1-21-1-fabric-java-21.md) | Minecraft 1.21.1, Fabric only, Java 21 | 2026-12-07 | active, amended by 007 |
| [003](003-license.md) | License: LGPL-3.0-only, public repository | 2026-12-07 | active |
| [004](004-the-check.md) | The check: ratchet, Error Prone, ruff, no layout formatter | 2026-12-07 | active |
| [005](005-ci.md) | CI: thin callers of the shared Gradle workflow | 2026-12-07 | active |
| [006](006-measured-in-wildcrest.md) | Every patch is measured in Wildcrest's play bench | 2026-12-07 | active |
| [007](007-a-patch-applies-where-it-fits.md) | A patch applies where it fits, whatever the targeted mod's version | 2026-12-07 | active, amended by 008 |
| [008](008-mixinsquared-for-other-mods-handlers.md) | MixinSquared, inside Tick's jar, to patch other mods' mixin handlers | 2026-12-07 | active, amended by 010 |
| [009](009-versioning-and-release.md) | Versioning and release: SemVer per mod, tags per mod, published by CI | 2026-12-07 | active |
| [010](010-tick-patches-a-mods-own-method-too.md) | Tick patches a mod's own method too, its injector not required | 2026-12-07 | active |
