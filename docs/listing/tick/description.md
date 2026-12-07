**Heatsink: Tick** takes off the server tick work that other mods repeat for nothing. Each fix was found by profiling a large Fabric modpack (over 500 mods), targets one mod, and was measured before and after.

Fabric · Minecraft 1.21.1 · server, and single player

## What it does

- **Extra Spell Attributes**: on every read of a creature's health, it checks a "dissolution" attribute before it checks whether the creature has the dissolution effect, which it almost never has. Reading that attribute costs, all the more with Origins installed. Heatsink checks the effect first: the health is the same, without the attribute's cost.
- **Origins (apoli)**: on every read of any attribute of any creature, apoli looks through the creature's attribute powers. When none of them changes that attribute, Heatsink gives the value straight away; otherwise apoli works as usual.

The targeted mods give the same values as before, only faster.

## Measured

In the modpack where they were found, at a spawn with about 185 creatures around: Extra Spell Attributes' health check took 5.4 % of the server thread, 1.0 % with Heatsink: Tick; apoli's attribute check 5.3 %, 1.1 % with it. The server's tick there fell from 23.7 ms to 20.5 and 21.7 ms in two games (8 to 13 %). Places with fewer creatures gain less. Expect the gain to depend on your pack.

## Safe by design

- A fix applies only when its mod is installed and its code still has the shape the fix needs. Otherwise the fix is skipped, the log says why, and the game runs as it would without Heatsink.
- Each fix that applies writes one line to the log: `patched <mod> <version>: ...`.
- Without Extra Spell Attributes or Origins, Heatsink: Tick does nothing.

## Compatibility

Tested with Extra Spell Attributes 1.6.0 and Origins 1.13.0-pre.3 (apoli 2.12.0-pre.3), on Fabric Loader 0.20.1, in single player.

## Packs

- Install it where the server runs: on a dedicated server, or on the client for single player. Players joining a server do not need it.
- MixinSquared, the library it uses, comes bundled with it: no dependency to install.
- LGPL-3.0-only: use it in any modpack.

## Feedback

Bugs and ideas: [GitHub issues](https://github.com/JordanOlivet/heatsink/issues). Source: [github.com/JordanOlivet/heatsink](https://github.com/JordanOlivet/heatsink).
