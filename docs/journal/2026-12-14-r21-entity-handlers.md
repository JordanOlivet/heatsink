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
