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

## Step 2: ZGC against G1, and spark's background profiler

Wildcrest's bench got `--gc zgc` (Java 21's generational ZGC in place of the launcher's G1 and its flags) and keeps `gc.log`, every stop of the game's threads with its length. One play game each, back to back on A2 after a throwaway game, the GPU in P0; means of the nine scenes, stops over the last 300 s of each game.

| Game | FPS | 1 % low | Server tick (ms) | Heap (MB) | Stopped in 300 s | Stops over 10 ms |
|-|-|-|-|-|-|-|
| G1, throwaway (`2026-12-15-2326`) | 142.0 | 74.7 | 10.4 | 6212 | 8.7 s | 151 |
| G1 (`-2333`) | 143.7 | 75.7 | 10.3 | 6303 | 8.3 s | 147 |
| ZGC (`-2340`) | 141.2 | 68.7 | 11.6 | 7612 | 18.5 s | 701 |
| G1, spark's background profiler off (`-2348`) | 142.8 | 78.2 | 10.0 | 6110 | 3.5 s | 137 |
| ZGC, spark's background profiler off (`-2355`) | 137.9 | 60.5 | 12.2 | 7600 | 0.9 s | 13 |

**ZGC is ruled out at the pack's 8 GB.** Its own pauses are short (0.7 s in 300 s against G1's 3.4 s), but the heap has no room for it: 89 to 97 % full after its collections, 6 to 8 collections a second, 5257 and 6972 threads stopped by `Allocation Stall` in the two games. Those stalls are no safepoints, so the table's stops do not show them; the 1 % lows do. A larger heap could change the answer, at the price of the memory the pack asks for: not tried.

**spark stops the game a hundred times a second.** Its background profiler (`backgroundProfiler`, on by default) samples the threads through the JVM's thread dumps every 10 ms, and each is a safepoint: about 30,000 in 300 s, 4.8 to 5.3 s stopped, 1.6 to 1.8 % of the time, more than G1's collections in the same time (3.4 s). ZGC makes each dump dearer (18 s). Wildcrest's `.gitignore` leaves out `config/spark/`, so its players have the default. Off, the average frame rate does not move (142.8 against 142.0 and 143.7); the 1 % low reads 78.2 against 74.7 and 75.7, one game, not proof of a gain. Every bench row so far ran with it on.

G1's pauses stay: 45 remarks (about 15 ms each, up to 84) and some 180 young collections (about 14 ms each, up to 63) in 300 s. What lowers them is a lower allocation rate (R-10.1).

## Step 3: Farfield's performance lines

Wildcrest's commit `83f9a99`: `performance_logs=false` for players, and the bench turns the lines on by `-Dfarfield.perfLogs=true`. Proven by the five games above, which ran with the setting off and still gave the fill times the results read.

## Step 4: spark's background profiler off in Wildcrest

Wildcrest's commit `9d5fe41`, on the user's word: `config/spark/config.json` is tracked with `backgroundProfiler` at false, spark's other files still ignored. The two games of step 2 without the profiler ran with that setting. The bench's rows before 2026-12-16 all ran with it on: a new reference comes first for the patches below.

## What comes next

Seven patches, after Heatsink: Core (R-24), which gives Render the shapes four of them need. By side (ADR-001):

- Render (R-23.2): Cosy Critters first, the largest and simplest, then Cobblemon, Wavify, Atmosfera. Cobblemon's is a handler merged into `ItemRenderer`: Render embeds MixinSquared for it.
- Tick (R-23.3): Accessories, Better Combat, Frostiful, whose code the server thread runs too.

Cosy Critters' night test is in another of its classes (`Util.isDay`: the day time modulo 24000, below 13000), which the patch computes itself: it rests on that method's shape (`alsoRestingOn`), so a version that changes the hours leaves the patch out.
