# ADR-007 — A patch applies where it fits, whatever the targeted mod's version

**Date**: 2026-12-07 · **Status**: accepted · **Amends**: ADR-002, its clause that a patch names the versions it targets and that other versions come when a need does

A Heatsink patch is a mixin into another mod's code. Each mod's mixin plugin applies a patch only when the targeted mod is loaded and the targeted method still has the shape the patch was written against: the method, by name and descriptor, and the call the patch replaces inside it (`Patch.fits`, read from the class's bytecode before the mixin applies). A patch that does not fit is left out with a warning naming the mod, its version and the method, and the game starts as it would without Heatsink; a patch that applies writes one line to the log (`patched <mod> <version>: <what>`), so a log proves it ran.

The mixins name their targets as strings (`@Mixin(targets = ...)`, `remap = false`) and have no compile dependency on the targeted mods: the build and CI need none of their jars, and the shape check stands in for the compiler's.

Each mixin's injector names the targeted method with its descriptor, the method the shape check reads (`PatchesMatchMixinsTest` holds the two together): a name alone could pick an overload the check did not read.

The limit: the check reads the targeted class as its mod ships it, before other mods' mixins. Another mod's mixin that replaces the same call would still make ours fail to apply, and the game stop at start, every injection being required; none is known in Wildcrest.

Rejected: a table of the versions each patch was verified on. It is wrong for any version nobody has read yet, both ways: it would leave out a newer version whose code is the same (FancyMenu 3.11.0 and JourneyMap 6.0.10 still make the same calls as the versions read), and a version listed by mistake would crash the game at start, every injection being required (`defaultRequire: 1`).
