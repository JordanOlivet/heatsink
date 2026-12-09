# 2026-12-09 — Optimizing the game itself: the vision

A question and answer session with the user, before any work: should Heatsink grow from patches of other mods' repeated work into a suite that optimizes Minecraft itself, rewriting parts of the game where needed. No code and no measure came out of it; this file records what was decided, what was ruled out and what was assumed. Each structuring decision still needs its ADR.

## What the scouting found

- The modpack the user named as the test platform, the CurseForge instance "Medieval MC [FABRIC] MMC3", is Wildcrest: 531 mods, and the play, chunks and world benches Heatsink already measures in (ADR-006).
- It already holds Sodium 0.6.13, Iris 1.8.8, Lithium 0.15.3, C2ME, ScalableLux, FerriteCore, ModernFix, ImmediatelyFast, Krypton, Entity Culling, BadOptimizations, ServerCore and Farfield.
- On A1 (Ryzen 7 5800X, RTX 4070 Ti SUPER, 1920 x 1080), from Wildcrest's `docs/perf.md`: about 75 FPS at the spawn with a 1 % low of 39, a server tick of 19 to 20 ms, the GPU loaded at about 40 %, so the CPU bounds the frame rate. While Chunky generates: 21.1 chunks/s, 17.8 FPS, a tick of 45.8 ms. The start takes about 122 s.
- How the pack's mods are tied to the performance mods (their `fabric.mod.json` and the package names in their classes and mixin configs, read from the 531 jars): 18 mods are written against Sodium's classes and 22 against Iris's, Farfield among both; 3 against Lithium's. Iris depends on Sodium, and the pack's shader needs Iris.

## Decisions

### Goal

- Every metric is in scope in the end: frame rate, 1 % low, server tick, chunk generation, start, memory. One at a time, not all at once.
- The public is first any heavy Fabric 1.21.1 modpack, Wildcrest standing for them; any player, vanilla included, is the ideal the user keeps in mind.
- No global figure to reach. A subject opens when its subsystem weighs at least 5 % of a thread that bounds a metric and no installed mod already covers it well. When nothing passes that line, Heatsink stays on Render's and Tick's present model.

### Where the gain is sought, and how deep

- Sodium and Iris stay the base of chunk rendering and shaders. They are studied again only if a profile shows that they bound the rest, and what to do is decided then.
- Outside rendering, a blank page is allowed: the tick, the AI, the generation, the lighting, the rendering of entities, in place of Lithium or C2ME where a profile justifies it.
- The depth follows the profile: a narrow patch first, an algorithm replaced when a patch is not enough, a subsystem rewritten only when it weighs much and no mod covers it.
- Parity with vanilla is strict by default. A change that departs from vanilla's behavior exists only as an option, off by default, documented with what it changes.
- Threads: the common work moves computations with no shared state off the main threads and applies their result on the thread they came from. A parallel tick is a research track of its own, in a separate experimental mod, off by default; nothing else depends on it.

### Compatibility

- With Lithium, C2ME and ScalableLux: both stay installed, patch by patch. Where both patch one target, the measure says which applies: ours steps aside, or theirs is turned off through its own mechanism. No incompatibility is declared.
- The dedicated server is supported and measured from the start.
- Minecraft 1.21.1 only (ADR-002 holds). The logic stays in classes that do not depend on the game, so a port remains possible; it is decided mod by mod.

### Structure

- Render and Tick keep what they are: patches of other mods' repeated work, applied only where the targeted mod is.
- Each rewritten subsystem becomes a mod of the monorepo (ADR-001), created when its subject starts.

### Measure and proof

- The bench is cut by the resource it tests, not by a resolution: the render thread's CPU (1920 x 1080, where the GPU never bounds: today's play bench), the server's CPU, the memory (allocation rate and garbage collection pauses, new), and a "real use" run at 2560 x 1440 made again at each milestone. A patch runs the bench of the resource it touches. A GPU bench comes when a subject needs one.
- The dedicated server's bench: a server without a client, whose simulated players move and load chunks along a fixed scenario; on A1 first, then on the user's own server.
- The bench moves into Heatsink, in one copy that takes the instance as a parameter; Wildcrest calls it. A new ADR supersedes ADR-006. The move comes after the map below, which needs only today's bench.
- Parity is proven by differential tests: at the unit level, the rewritten code and vanilla's get the same generated inputs and must give the same outputs; at the integration level (R-3, to build), the same seed and the same number of ticks with and without the mod must give the same world state. A rewrite ships with both.
- What keeps a change depends on its depth. A narrow patch: the profile shows the share it removes (at least 1 % of its thread) and the bench does not regress. A replaced algorithm or a rewrite: a gain in its resource's bench beyond the noise, two games on each side, with no overlap.

### Frame

- The first milestone is a map of the game's own costs: the play, chunks and world benches profiled, each subsystem ranked by its share of each thread, with who covers it already and the lever that could apply. About two sessions, no mod code.
- The new mods live in Wildcrest first. The user decides when each goes to the stores, case by case.

## Ruled out

- A stack that needs no other performance mod, the user's first wish, to leave behind the years of debt those mods carry: Sodium's debt is mostly its compatibility surface (the 18 and 22 mods above, and the shader pipeline), which a stack of our own has to rebuild before a pack can use it. Kept as a blank page outside rendering.
- A parallel tick as the central design: MCMT tried it with unchanged mods and stayed unstable, Folia is stable only by breaking nearly every plugin, and a parallel tick changes the order of the ticks, against strict parity. Kept as the research track.
- A bench at the resolution the user plays at (2560 x 1440 or 3840 x 2160) for every A/B: there the GPU may bound the frame rate and hide a CPU gain. Kept as the "real use" run.
- One mod with a switch per patch, or the new work inside Render and Tick: one version for everything in the first case, two natures of patch under one promise in the second.
- A replacement declared against Lithium or C2ME: everything the other covers has to be covered before a player gains by switching.
- Publishing each new mod to the stores from its first verified version, and a written criterion for "mature" (two weeks in Wildcrest and a run in a second pack): the user decides case by case.
- The bench kept in Wildcrest, or in a repository of its own.
- Several Minecraft versions from the start, or following the latest one.

## Assumed without asking

- The order: the map on today's bench, then the bench's move, then the new benches, then the first subjects.
- A1 is the reference machine; the user's coming CPU change starts new series, as Wildcrest's `docs/perf.md` already says.
- When a mod outside the performance mods touches a patch's target, the patch steps aside and logs it (ADR-007, extended), and each patch has its switch in a configuration file.
- `Patch` and the mixin plugin are factored when the third mod arrives (rule of three).
- The parallel tick's track opens after the common work's first results; its stop criterion is written in its plan then.

## Open

- What the user's server is (CPU, system): needed only when the dedicated server's bench moves there.
- How a version of a new mod reaches Wildcrest before the stores (ADR-016): settled with the first such mod's release workflow.
- The ADR on the bench cut by resource and its move, which supersedes ADR-006: written with the move (R-9).

## The ADRs (R-7)

Six decisions, ADR-011 to ADR-016: the scope and the depth (011, which also amends what keeps a patch in ADR-006), parity (012), threads (013), living with the performance mods (014, which extends ADR-007 to the game's classes), one mod per subsystem (015, amending ADR-001), publication (016, amending ADR-009 for those mods). `CLAUDE.md` gets a section on the game's own code, and `STATUS.md` a line.

A review by an agent without this session's context found no broken reference and no private detail, and these, all corrected: ADR-014 said that ours steps aside against C2ME and ScalableLux, which emptied ADR-011's blank page for the generation and the lighting in Wildcrest, and froze jar versions and an unverified effect in a decision; ADR-011's header named too little of what it changes in ADR-006 and did not say whether its lines bind Render and Tick; "released" in ADR-012 could be read three ways; `CLAUDE.md` gave only the stepping aside; ADR-013 said the game works on two threads, when it already has worker threads; "the user" read as the player for a public reader; statements on other projects given as facts (MCMT, Lithium, "years of debt"); ADR-015's file name. Left as it is: "covers it well" stays the author's judgment, said so in ADR-011.

What the ADRs say beyond the session's words, each Claude's reading, for the user to correct:

- ADR-012 reads "a rewrite ships with both" as a replaced algorithm or a rewritten subsystem, as the question put to the user did, and "ships" as a tagged version, to Wildcrest alone or to the stores; a jar built for a bench or a test game is not one.
- ADR-011 applies the line of a narrow patch (1 % of its thread, no regression) to Render and Tick too, the user's answer saying "as today"; it leaves a subject on the memory or the start to state its own line, the 5 % of a thread not fitting them.
- ADR-014: where a performance mod has no mechanism to turn one of its patches off (C2ME and ScalableLux, below), ours steps aside until the subject that needs theirs to give way decides how, in its plan. In Wildcrest, which holds both, a rewrite of the generation or of the lighting meets that question first.
- ADR-013 leaves aside the work the game already does on worker threads (chunk generation, lighting, chunk meshes): the rule is about what leaves the two main threads.
- ADR-016 and the ADRs say "the author" where this journal says "the user".

Options put to the user and not chosen, which the ADRs list as rejected and the "Ruled out" section above lacks: for parity, departures a player cannot see on by default, no departure at all, the comparison in game alone, the unit level alone; for threads, no thread at all; for the performance mods, always stepping aside.

Checked for ADR-014, in the jars of Wildcrest's `mods` folder: Lithium 0.15.3 and Sodium 0.6.13 each hold the string of their options key (`lithium:options`, `sodium:options`), the way another mod turns one of their patches off; no such key was found in C2ME 0.3.0+alpha.0.362 (its 28 nested jars read too) nor in ScalableLux 0.1.0.1. Not verified: that a key set in a mod's `fabric.mod.json` does turn a Lithium patch off in a game; the first patch that needs it checks it.

## Roadmap

Proposed by Claude and accepted by the user the same day, in this order, at the head of "Not scheduled" since none belongs to a version of Render or Tick: R-7 (the ADRs), R-8 (the map), R-9 (the bench's move), R-10 (the benches by resource), R-3 (the integration level, extended to the comparison of parity in game), R-11 (the parallel tick's track). No subject per subsystem yet: R-8.3 proposes them from the map.
