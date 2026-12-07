# ADR-004 — The check: ratchet, Error Prone, ruff, no layout formatter

**Date**: 2026-12-07 · **Status**: accepted

`uv run tools/check.py`, from the repository root, is the one check run before each commit and by CI: the file size ratchet (600 lines, `ratchet-baseline.txt`), the ADR numbers, white space hygiene, the roadmap, ruff on the Python tools (`ruff.toml`, version pinned in the script), and each mod's `test` task, whose compilation runs Error Prone.

Error Prone (Gradle plugin `net.ltgt.errorprone` 5.2.0, `error_prone_core` 2.53.0, pinned in each mod's `fabric/build.gradle`) fails the compilation on its own error rules and on seven named ones that point at real bugs: `EmptyCatch`, `FutureReturnValueIgnored`, `IntLongMath`, `ListRemoveAmbiguous`, `MissingOverride`, `ModifyCollectionInEnhancedForLoop`, `NarrowCalculation`; its warnings are off. The ratchet comes from `JordanOlivet/ci-workflows`, pinned to a commit (tag v1.0.21).

No layout formatter, as on Farfield and Krios: on regular code it cuts and joins lines for no gain.
