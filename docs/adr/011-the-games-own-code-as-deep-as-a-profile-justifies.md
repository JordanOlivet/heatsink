# ADR-011 — Heatsink also optimizes the game's own code, as deep as a profile justifies

**Date**: 2026-12-09 · **Status**: accepted · **Amends**: ADR-006, on what keeps a change and on how many games prove one

Render and Tick take off the work that other mods repeat. Heatsink now also optimizes the game's own code, for every metric in the end (frame rate, 1 % low, server tick, chunk generation, start, memory), one subject at a time. The public is first any heavy Fabric 1.21.1 modpack, Wildcrest standing for them; ADR-002 holds, and the logic stays in classes that do not depend on the game, so a port to another version remains possible and is decided mod by mod.

Where the gain is sought:

- Sodium and Iris stay the base of chunk rendering and shaders: no Heatsink mod replaces Sodium's chunk renderer or Iris's shader pipeline. They are studied again only if a profile shows that they bound the rest, and a new decision says what to do then.
- Everywhere else (the tick, the AI, the generation, the lighting, the rendering of entities), a blank page is allowed, in place of what a performance mod does where a profile justifies it. ADR-014 says how both stay installed.

How deep, in this order, each step justified by a measure: a narrow patch; an algorithm replaced, when a patch is not enough; a subsystem rewritten, only when it weighs much and no mod covers it.

A subject opens when its subsystem weighs at least 5 % of a thread that bounds a metric, in a profile of one of Wildcrest's benches, and no installed mod already covers it well; who covers what is read in that profile, and the judgment is the author's when the subject is proposed. The line is written for the metrics a thread bounds: a subject on the memory or on the start states its own line when it is proposed. There is no global figure to reach: when nothing passes the line, Heatsink stays on Render's and Tick's model.

What keeps a change depends on its depth, for every Heatsink mod, Render and Tick included:

- A narrow patch: the profile shows the share it removes, at least 1 % of its thread in a measured scene that the patch's journal names, and the bench does not regress. One game on each side, as ADR-006 says.
- A replaced algorithm or a rewritten subsystem: a gain in the bench beyond its noise, two games on each side, with no overlap between the two sides' rounds.

The bench is ADR-006's until the decision that moves it and cuts it by resource (R-9) supersedes that one.

A mod that works on the server's side starts and works on a dedicated server, and is measured there once that bench exists (R-10.3).

Rejected:

- A stack that needs no other performance mod, to start from a blank page instead of the debt the author sees in years of their history. What weighs most in Sodium is its compatibility surface: in Wildcrest, 18 mods are written against Sodium's classes and 22 against Iris's, and the pack's shader needs Iris, which needs Sodium. A stack of our own would have to rebuild that surface before a pack could use it.
- A global figure to reach, set before any profile ranks the game's subsystems.
- A subsystem chosen before a profile: months may go into one that bounds nothing.
- Several Minecraft versions from the start, or following the latest one: each change made and tested twice in the first case, Wildcrest lost as the place of the measure in the second.
