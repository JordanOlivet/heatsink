**Heatsink: Tick** takes off the server tick work that other mods repeat for nothing. Like Heatsink: Render, each fix is found by profiling a large Fabric modpack, targets one mod, and is measured before and after.

Fabric · Minecraft 1.21.1 · server, and single player

## Not there yet

No release yet. Its first fixes are in progress: work that the server tick spends on Origins' attribute calculations and on Extra Spell Attributes, at a busy spawn.

## Safe by design

- A fix applies only when its mod is installed and its code is still the one the fix was written for. Otherwise the fix is skipped, with a warning in the log, and the game runs as it would without Heatsink.
- Each fix that applies writes one line to the log.

## Packs

- Install it where the server runs: on a dedicated server, or on the client for single player.
- LGPL-3.0-only: use it in any modpack.

## Feedback

Bugs and ideas: [GitHub issues](https://github.com/JordanOlivet/heatsink/issues). Source: [github.com/JordanOlivet/heatsink](https://github.com/JordanOlivet/heatsink).
