# The release of Heatsink: Tick 0.3.0 and Heatsink: Render 0.2.0

Subject: the release of the patches of R-17.1, R-21 and R-23.3 as Tick 0.3.0, and of R-23.2 as Render 0.2.0, decided by the user on 2026-12-16 after R-23.4's measure. Each adds patches, so MINOR (ADR-009). The first releases that embed Heatsink: Core 0.1.0 (ADR-020), and Render's first that embeds MixinSquared (ADR-021).

## Decided

- One pull request for both versions and both store pages, then two tags, `tick/v0.3.0` first, `render/v0.2.0` once Tick's run is read (the user, 2026-12-16).
- The roadmap: a section per mod under "Released", Tick 0.3.0 with R-17, R-21, R-23 and R-24, and R-25, the release; Render 0.2.0 with R-26, the release of R-23.2 (the user, 2026-12-16).

## The store pages

Brought to the release from the journals (`2026-12-14-r17-biome-lookups.md`, `2026-12-14-r21-entity-handlers.md`, `2026-12-16-r23-render-patches.md`, `2026-12-16-r23-tick-patches.md`, `2026-12-16-r23-measure.md`); the versions in "Compatibility" are those of the `patched` lines of R-23.4's "after" game (`2026-12-16-1540`), Fabric Loader 0.20.1.

- Tick's page names its new fixes, and says a client joining a server gets those of the code it runs too: Tick's metadata was already `"environment": "*"` and all its mixins are common, apoli's pose check aside (client only); all but Biome Dither's and BCLib's run on the client, and Accessories', Better Combat's, Frostiful's and the pose check were measured on its render thread, in single player only. Its mod description, in `gradle.properties`, says the client as well, and so does the README's line.
- Render's page names its four new fixes and the libraries it bundles: it says "not even Fabric API" still, its `depends` naming none.
- Each figure comes from R-23.4's one game on each side, the FPS said to be within what two games can differ by.

## The review

By an agent without the context, given the diff, the listing rules and the journals. The versions, the summaries' lengths, the bundled libraries ("not even Fabric API": Render's Wavify fix uses Fabric API's tags only where Wavify does) and the figures themselves held. Fixed, all nine points:

- The conditions of the measures: the new figures are of games with Heatsink on both sides, the earlier fixes in the "before"; Render 0.1.0's and 0.2.0's on two machines; Tick 0.1.0's with Render in both games, and their 42 ms spike put back.
- R-21's 6 points are a sum of four pairs of games, 0.9 of them the pose check, which a dedicated server does not apply.
- Accessories' parity as its journal has it: the same answer 25 million times in a game, and a creature's slots checked again up to 50 ms sooner after 30 s without questions.
- What a joining client gets: every fix of code it runs, all but Biome Dither's and BCLib's; the line on Tick 0.1.0's game with only two mods; "the same models" on Render's page; world generation in Tick's first line.

## Verified

- The check: 10 steps passed, after the review's fixes. Core's step: `Core 0.1.0: 4 release tags here, 0 of them with a Core`.
- The changelogs the release workflows will build (`git log <previous tag>..HEAD -- mods/<mod> mods/core`, without docs, chore, ci and test): read before the tags.
