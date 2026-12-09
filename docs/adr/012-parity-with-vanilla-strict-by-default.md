# ADR-012 — Parity with vanilla, strict by default

**Date**: 2026-12-09 · **Status**: accepted

A Heatsink change to the game's own code (ADR-011) gives what vanilla gives: the same results, the same order of effects, the same random draws. A world played with the mod and the same world played without it stay the same world, which is what Lithium aims at too.

A change that departs from vanilla's behavior exists only as an option, off by default, documented with what it changes for the player, for a farm and for another mod.

The proof is a differential test, at two levels:

- Unit: the rewritten code and vanilla's get the same generated inputs and must give the same outputs.
- Integration (R-3): the same seed and the same number of ticks, with and without the mod, must give the same world state. R-3 defines what is compared, and first shows that two runs without the mod agree.

A replaced algorithm or a rewritten subsystem is released with both; until the integration level exists, none is. "Released" is a tagged version (ADR-009), whether it goes to Wildcrest alone or to the stores (ADR-016); a jar built for a bench or a test game is not one. A narrow patch, whose parity is read in its code, keeps the unit tests of its logic.

Rejected:

- Departures a player cannot see, on by default: "cannot see" has no proof against the mods of a heavy pack and the farms that lean on vanilla's exact order.
- No departure at all, not even as an option: it gives up gains such as less work for far entities, which a player may want to choose.
- The comparison in game alone: a rare difference goes unseen, and is hard to trace to its cause.
- The unit level alone: it sees neither what happens between subsystems nor with other mods.
