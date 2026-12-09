# ADR-016 — A new mod is played in Wildcrest first; the author decides when it goes to the stores

**Date**: 2026-12-09 · **Status**: accepted · **Amends**: ADR-009, for the mods of ADR-015

Render and Tick are published to Modrinth and CurseForge by each tag (ADR-009), and stay so.

A mod of ADR-015 changes the game's own code, and a bug in a player's game costs support, or a world. It is played in Wildcrest first, and its first versions are not published to the stores. The author decides when each mod goes to Modrinth and CurseForge, mod by mod, with no written criterion; from then on its tags publish as ADR-009 says.

How a version reaches Wildcrest before that (a GitHub Release alone, or a jar built on the author's machine) is settled with the first such mod's release workflow.

Rejected:

- The stores from the first verified version, the experimental mod left aside: reports from other packs would come sooner, on the compatibility that is the main risk, at the price of supporting players before the author chooses to.
- A written criterion for "mature" (two weeks in Wildcrest with no bug traced to the mod, and a game in a second heavy pack): the author keeps the decision.
