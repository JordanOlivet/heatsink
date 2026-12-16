# The release of Heatsink: Tick 0.3.0 and Heatsink: Render 0.2.0

Subject: the release of the patches of R-17.1, R-21 and R-23.3 as Tick 0.3.0, and of R-23.2 as Render 0.2.0, decided by the user on 2026-12-16 after R-23.4's measure. Each adds patches, so MINOR (ADR-009). The first releases that embed Heatsink: Core 0.1.0 (ADR-020), and Render's first that embeds MixinSquared (ADR-021).

## Decided

- One pull request for both versions and both store pages, then two tags, `tick/v0.3.0` first, `render/v0.2.0` once Tick's run is read (the user, 2026-12-16).
- The roadmap: a section per mod under "Released", Tick 0.3.0 with R-17, R-21, R-23 and R-24, and R-25, the release; Render 0.2.0 with R-26, the release of R-23.2 (the user, 2026-12-16).

## The store pages

Brought to the release from the journals (`2026-12-14-r17-biome-lookups.md`, `2026-12-14-r21-entity-handlers.md`, `2026-12-16-r23-render-patches.md`, `2026-12-16-r23-tick-patches.md`, `2026-12-16-r23-measure.md`); the versions in "Compatibility" are those of the `patched` lines of R-23.4's "after" game (`2026-12-16-1540`), Fabric Loader 0.20.1.

- Tick's page names its new fixes, and says some of them run on the client too (Accessories, Better Combat, Frostiful, apoli's pose check): Tick's metadata was already `"environment": "*"`; a client joining a server gets those, measured in single player only. Its mod description, in `gradle.properties`, says the client as well, and so does the README's line.
- Render's page names its four new fixes and the libraries it bundles: it says "not even Fabric API" still, its `depends` naming none.
- Each figure comes from R-23.4's one game on each side, the FPS said to be within what two games can differ by.
