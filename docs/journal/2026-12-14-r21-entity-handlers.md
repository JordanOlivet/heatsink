# R-21: the other mods' handlers merged into the entity tick

Subject: the other mods' handlers merged into `Entity` and `LivingEntity`, which R-8's cost map put at 27 to 31 % of the server thread; a profile handler by handler, then Tick patches where one repeats for nothing (ADR-008).

## Step 1: the handlers by their share

A tally of every merged handler frame (`handler$`, `wrapOperation$`, `wrapMethod$`, `modify...$`, `redirect$`) on the server thread, inclusive (the handler anywhere on the stack) and nearest the leaf, over the nine measured scenes of one profiled play game on A2 with the pack as it is (`2026-12-14-2243`, 1310 samples of the server thread, Wildcrest's template of 22:40; Tick 0.2.0). R-8's play game on A1 (`2026-12-13-0135`, 5010 samples, Tick 0.1.1) gave the same order.

The large shares are wrappers, not costs: Aether's level and entity tick events (93 % and 77 % inclusive), Neruina's guard against a crashing entity (81 %) and Sparkweave's entity tick (77 %) wrap the whole tick, and their own frames run little (Aether 0.4 % of the thread in R-8's game). The handlers with a cost of their own, inclusive, on A2:

| Handler | Inclusive | Read in its jar |
|-|-|-|
| Fabric API's path node types (`PathfindingContext.onGetNodeType`) | 3.3 % | not read yet: 2.75 % of it is the block read it asks, 0.53 % its registry lookup |
| Cardinal Components' entity tick (`ServerLevel.tick`) | 3.2 % | no lever: it calls every mod's server-ticking components; its share is theirs |
| Soulslike Weaponry's living tick (`interceptTick`) | 3.1 % | a lever: the entity's stats looked up about five times a call, and a posture bound computed each tick that only its sign decides; a patch of the mod's own listener (ADR-010) |
| Thermoo's temperature tick | 3.1 % | a small exact lever only (three calls to an empty controller); skipping the temperature events would drop Frostiful's and Scorchful's effects |
| Tick's own patch of apoli's attribute handler (`noPowerForThisAttribute`) | 2.8 % | 2.6 % in the handler itself: the method handles' adapters and casts, called on each attribute read; to read |
| Friends and Foes' zombie horse event (`ServerLevel.tickChunk`, wrapped) | 2.7 % | no lever: it wraps the game's chunk tick, whose share it is |
| apoli's item stack holder (`updateItemStackHolder`) | 2.4 % | the slot walk Tick 0.1.1 already made unboxed; a new weak reference per stack per tick, skippable exactly, but its share in the profile is small |

How each was read: an agent read the five first handlers in their jars (`javap`); the shares under each handler (`readings/r21-under.txt` of the game) come from a second tally of what runs below it.

No handler holds a large share removable by a narrow patch: each costs 2 to 3 % inclusive, and what a patch would remove is a part of it. ADR-011's line is 1 % of the thread per patch.

## Step 2: Tick's own check of apoli's attribute powers

The probe (`AttributeTally`, branch `feat/probe-attribute-reads`) counted every attribute read on the server thread in one play game (`2026-12-14-2304`): 32,372,240 reads in 5936 ticks, about 5450 a tick, 1 % by the player; 100 % of them of an entity holding no apoli power at all. The check (Tick 0.1.1's patch of apoli's handler) listed the owner's ModifyAttribute power types on each: two lists allocated, for none.

A fast path (`daffedb`, branch `feat/tick-apoli-no-powers`, its rule `holdsNoPower` tested and seen failing on a stub) reads apoli's component and answers at once when it is absent or its table of powers empty, as apoli's handler does. Profiled in one play game (`2026-12-14-2326`, the template of 23:22, a few ore tags apart from the game before): the check's share did not fall, 3.7 % of the server thread (46 of 1250 samples) against 2.8 % (37 of 1310) before. With so few samples the two differ by about one and a half times their noise; the fast path shows no gain, and is not proposed. Its samples all land on one bytecode of the merged handler, the boxing of the value it returns, inlined: the listing was likely already removed by the compiler's escape analysis, and the cost left is the read itself, about 60 ns for each of 5450 reads a tick (the injector's callback, the owner, the component lookup), which a per-read check cannot avoid.

What this shows about the measure: a profiled play game gives about 1300 samples of the server thread over its nine scenes (JFR's `profile` settings sample every 10 ms, and the server thread sleeps most of each tick). ADR-018's 0.3 % line is then 4 samples, below what one game can read; a share is readable to about 0.5 point at this count. Reading small patches needs more samples: a shorter sampling period in the bench's `--profile` (Wildcrest's `launch.py` passes `settings=profile`), or longer scenes.

## Step 3: the bench samples every 1 ms

Wildcrest's `--profile` now records with `method-profiling=max` (Java code sampled every 1 ms) and `maxsize=8g` (JFR's 250 MB default would drop the start of a long run): Wildcrest `044f58c` and `c5b23cc`, pushed, each flag held by a test of `tools/bench/test_profile_flags.py` seen failing first, the period read as 1 ms in a recording's active settings. The control game (`2026-12-14-2349`, the pack as it is, Tick 0.2.0, the template of 23:46): 7948 samples of the server thread in the nine scenes, against 1310 at 10 ms, six times as many (JFR's sampler does not reach every thread each millisecond); the recording 95 MB, as before. A share of 0.3 % is now about 24 samples, readable to about a tenth of a point. The handlers keep their order (`readings/r21-handlers.txt`): Cardinal Components 3.7 %, Friends and Foes 3.0 %, Soulslike Weaponry 2.9 %, Thermoo 2.9 %, apoli's item stack holder 2.1 %, apoli's attribute handler with Tick's check 2.0 %, apoli's type tag 1.9 %, PassableFoliage's collision shape 1.9 %, Eternal Starlight 1.7 %, Fabric API's path node types 1.5 %. This game is the profile before the next patches of R-21.
