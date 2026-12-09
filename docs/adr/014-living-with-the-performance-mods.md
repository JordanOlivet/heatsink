# ADR-014 — Living with the performance mods: both installed, patch by patch

**Date**: 2026-12-09 · **Status**: accepted · **Amends**: ADR-007, extended to the game's own classes

A Heatsink mod that patches the game's own code (ADR-011) may aim at a method that Lithium, C2ME, ScalableLux, Sodium or another performance mod patches too. It declares no incompatibility with them: a player keeps the mods they have, and gains from the first patch.

Where both patch one target, a measure says which of the two applies:

- ours steps aside when the other mod is loaded; or
- theirs is turned off, through the mechanism that mod gives to other mods where it has one (Lithium and Sodium read an options key from the other mods' `fabric.mod.json`). The first patch that needs it checks in a game that the key does what it says.

Where theirs should give way and the mod has no such mechanism, ours steps aside until the subject that needs it decides how, in its plan; a way that is not the other mod's own is a new decision.

The rule of ADR-007 extends to the game's classes: a patch applies only where its target fits. When another mod, whatever it is, has taken the target, the patch steps aside with a warning that names the target and the mod when it is known, and the game runs as it would without the patch; a patch that applies writes its line to the log. Its injectors are not required, as ADR-010's, so a target that no longer fits cannot stop the game at its start. How each mod detects a taken target is its own design, checked against the mods of Wildcrest.

Each patch has a switch in its mod's configuration file, so a pack's author turns one patch off without removing the jar. The options of ADR-012 live in the same file.

Rejected:

- A replacement declared against the mod (`breaks`): everything that mod covers has to be covered before a player gains by switching.
- Stepping aside as the only rule, wherever a performance mod patches: the blank page of ADR-011 would then change nothing for the players who have those mods, the public this work is for.
