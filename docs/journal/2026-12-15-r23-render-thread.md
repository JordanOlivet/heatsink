# R-23: the render thread read at 1 ms

Subject: the mods' code on the client's render thread, read as R-21 read the server thread, then patches where one repeats work for nothing (ADR-018, ADR-019). Farfield read with it, on the user's word.

## Step 1: the thread by mod

Three play games recorded for R-21 (`2026-12-15-1617`, `-1735`, `-1748`, Java sampled every 1 ms, A2), the nine measured scenes: 31,637 samples of the render thread. Each sample goes to the mod code nearest its leaf (`readings/r23-render-thread.txt` and `r23-units.txt` of the last game). Iris 10.8 %, Sodium 10.7 %, Farfield 8.7 %, Accessories 5.1 %, Wavify 4.1 %, Cobblemon 3.6 %, Cosy Critters 3.0 %, then about thirty mods under 2.4 %.

**What a share is worth here.** JFR samples a thread only while it runs Java: a render thread inside the graphics driver, or waiting for the GPU, gives none. Farfield times its own frame: 0.21 ms of about 7.4 ms (135 FPS), 2.8 % of the time, where the samples say 8.7 %. So a point of this profile is about a third of a point of the frame time. What runs once a tick or less is worth more than its average: it falls on one frame.

Read in their jars by an agent, the removable part estimated from the code, nothing measured:

| Unit | Share | What repeats | Exact lever | Removable |
|-|-|-|-|-|
| Cosy Critters, `trySpawnMoth` | 2.55 % | 1334 biome lookups a tick for moths, the test that it is night after them | the night first; no random draw before the spawn | about 2.5, by day |
| Accessories, `isEntitySlotsValid` | 2.6 % of its 5.1 % | the same check, a boxed hash and a Guava cache read, on each question about an entity's slots | a yes kept on the capability for the tick | about 2.2 |
| Wavify, `RiverFlow.isRiverWater` | 2.35 % | every ten ticks, up to nine biome lookups a water column, the neighbours' shared | a memo of the positions, for one walk | about 1.8 |
| Cobblemon with ModernFix, `overrideItemModel` | 1.65 % | a 2D item model baked on each draw: ModernFix's dynamic resources take the baked model out and never put it back | the model kept in the handler until the resources reload | about 1.6 |
| Better Combat, Frostiful, Atmosfera | 1.7 % | a cheap test made after the costly one; a key rebuilt per comparison | the cheap test first; the value kept | about 1.1 |

About 9 points of the profile, so about 3 % of the frame time, and fewer uneven frames: Wavify's walk is some 4 ms on two frames a second, Cosy Critters' some 0.4 ms on each tick.

## Farfield

The pack has 1.3.0; the mod's `main` is 176 commits further, none aimed at the render thread's cost. Read from its own timers (`LOD renderer:` lines, 72 settled lines of 10 s, 95,950 frames), not from the profile's shares:

- 0.21 ms a frame on the render thread: commands 0.07, draw 0.05, blends 0.03, wanted 0.02, the rest 0.04. 0.73 ms on the GPU.
- The hole scan (`scanHoles`) is a diagnostic that runs only with the performance logs on, and the pack ships `performance_logs=true` (the mod's default is false): about 0.9 ms four times a second, a tenth of Farfield's time on the thread. The bench reads those log lines; the mod also takes them from `-Dfarfield.perfLogs=true`.
- Translucent sections are looked up twice and sorted again each frame: some tens of microseconds.
- 1.1 % of the samples fall on `RenderSettings.resize`, which does nothing on a settled frame; `availableProcessors()`, called for it on each frame, is 2.6 µs. The share is not explained, and Farfield's timers leave no room for it: taken as an artifact of the sampling.

So little is left to take on its processor side; its GPU time is three times larger.

## The garbage collector

Farfield's longest frames (10 to 90 ms, 23 in the three games) fall on any of its steps, so their cause is outside it. The recordings hold the collections: 506 in 741 s of settled play, 0.7 a second, the pause 11 to 12 ms at the median and up to 33 ms, 0.9 % of the time. Each stops the render thread: at 135 FPS a pause is one to four frames lost. The bench runs the Mojang launcher's flags (G1, a 50 ms pause goal). Four frames of 50 to 92 ms have no collection that long near them and stay unexplained.

That is R-10.1's subject (the allocation rate and the pauses). A first trial needs no code: the same games on Java 21's generational ZGC, whose pauses do not grow with the heap, against G1.
