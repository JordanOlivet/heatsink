# ADR-002 — Minecraft 1.21.1, Fabric only, Java 21

**Date**: 2026-12-07 · **Status**: accepted

The mods target Minecraft 1.21.1 on Fabric, Java 21, Mojang's mappings with Parchment in development. They patch other mods at the versions the Wildcrest modpack ships (its `docs/ROADMAP.md`, R-5.5 and R-5.6): a patch names its target mod and the versions it was written and verified against.

NeoForge, other Minecraft versions and other versions of the targeted mods come when a real need does: each has its own classes to patch and its own verification.
