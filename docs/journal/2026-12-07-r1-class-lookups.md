# 2026-12-07 — R-1: lookups of absent classes on the render thread

## Plan

Goal: take off Wildcrest's render thread the lookups of absent classes that FancyMenu and JourneyMap repeat, about 6 % of the thread at its spawn in the profile of 2026-12-06 (Wildcrest's R-5.5). Validated by the user on 2026-12-07.

The contract, read from the jars Wildcrest ships:

- FancyMenu 3.8.1, `de.keksuccino.fancymenu.util.mcef.MCEFUtil.isMCEFLoaded()` (`public static boolean`): `false` when its static flag `MCEF_critical_failure` is set; otherwise `Class.forName("com.cinemamod.mcef.MCEF", false, FancyMenu's class loader)`, `true` when it returns, `false` on any `Exception`. FancyMenu calls it each client tick (its `Minecraft` mixin, before the game tick) and on mouse events. Without MCEF, which Wildcrest lacks, each call builds and throws a `ClassNotFoundException`.
- JourneyMap 6.0.0-beta.66, `journeymap.common.util.ReflectionHelper.isInstanceOf(Object, String...)` (`public static boolean`): for each name, `Class.forName(name)` (the caller's loader, the class initialized) and `isInstance`; `true` on the first match, `false` on the first `Exception`. The radar's `RadarDrawStepFactory.isPokemon(Entity)` calls it for each entity drawn, with Cobblemon's `PokemonEntity` then Pixelmon's `EntityPixelmon`: with Cobblemon and without Pixelmon, every entity that is no Pokémon throws on the second name.
- Why keeping the answers is safe: on Fabric the classes a game can load are fixed at its start.

Approach: `ClassLookups` keeps `Class.forName`'s answer per name, initialization flag and loader, found or absent, and throws one exception built once for every absent class; two `@Redirect`s replace the `forName` calls of the two methods, so their own logic (FancyMenu's failure flag, JourneyMap's loop and its `false` on the first absent class) stays. A mixin plugin applies each patch only where it fits (ADR-007). Test levels: unit tests for `ClassLookups` and the shape check; the end-to-end proof is Wildcrest's play bench, before and after, and a profiled game (ADR-006).

Risks: a `@Redirect` conflicts with another mod's on the same call (none known); JourneyMap's `forName(String)` uses its caller's loader, which on Fabric is Knot for JourneyMap and Heatsink alike.

## Done

- Wildcrest's bench: `--add-mod JAR` adds a jar to the bench's copy only (Wildcrest commit `3c75feb`), so the template world stays valid for an A/B of a Heatsink jar.
- `ClassLookups`, `Patch` (the shape check), `HeatsinkRenderMixinPlugin`, the two mixins, ADR-007.
- Unit tests, 7, each seen failing on a planted bug and passing once it was removed: the answers not kept (`anAbsentClassReachesTheLoaderOnce`), the loader left out of the key (`eachLoaderGetsItsOwnAnswer`), a found class answered as absent (`aFoundClassIsTheOneClassForNameGives`, `forNameThrowsForAnAbsentClassAndGivesAFoundOne`), the shape check fitting everything (`doesNotFitAMethodThatNoLongerMakesTheCall`), ignoring the method's name (`doesNotFitAClassWithoutTheMethod`), never seeing the call (`fitsAMethodThatMakesTheCall`).
- Ruled out while writing the tests: counting a found class's lookups. The JVM records the classes a loader was asked for and does not ask it again, kept answers or not, so that count proves nothing.

## Review

A review by an agent without this session's context found two defects and three contradictions in the docs; all are fixed:

- The class was looked up inside `ConcurrentHashMap.computeIfAbsent`'s lock: a class's loading, or its static initializer (JourneyMap asks for initialized classes), that looks up again threw `IllegalStateException: Recursive update`, or from another thread could deadlock. Seen failing first (`aLookupMadeWhileLoadingAClassDoesNotBreakTheOuterOne`: `Recursive update`), then the lookup moved outside the map (`get`, then `putIfAbsent`).
- The `@Redirect`s named their method without its descriptor, while the shape check reads name and descriptor: an overload added later could be picked by Mixin and pass the check. The injectors now give the descriptor; `PatchesMatchMixinsTest` ties each mixin's annotation to its `Patch` entry and each listed mixin to an entry, seen failing on the name-only annotations, on a planted wrong descriptor and on a mixin listed without an entry.
- No test failed when the initialization flag was left out of the cache's key: `aLookupThatInitializesIsNotAnsweredByOneThatDidNot`, seen failing on that planted bug.
- The shared exception is now built without a stack (`fillInStackTrace` empty), and its message says what is true: absent at its first lookup.
- Docs: `CLAUDE.md`'s integration row still said a patch that does not apply fails the game's start, which ADR-007 changed; ADR-007 now states it amends ADR-002's version clause, and the index marks it; `CLAUDE.md` spoke of each mod's plugin while Tick has none; ADR-007 names its limit (another mod's mixin on the same call); `CLAUDE.md` held a path of the author's machine, in a public repository.

## Verified

- In game, Wildcrest's play bench with the jar added (`--add-mod`): the log has `patched fancymenu 3.8.1: ...` and `patched journeymap 1.21.1-6.0.0-beta.66: ...`, and the game ran its whole scenario (Wildcrest `.bench/results/2026-12-07-1912`).
- Measured (ADR-006), one game each, back to back on A1, the GPU in P0 in 9 measures of 9 (Wildcrest `docs/perf.md`, play table):

| Scene | Without (FPS mean / 1 % low) | With |
|-------|------------------------------|------|
| spawn | 70.5 / 33.4 (66.7 to 72.1) | 72.7 / 38.1 (69.0 to 75.7) |
| forest | 92.9 / 46.3 (88.8 to 95.2) | 93.0 / 48.9 (89.7 to 96.0) |
| peaks | 87.8 / 43.8 (83.7 to 96.3) | 95.7 / 51.2 (92.0 to 99.7) |

  The means stay within the 5 % between two games of the same pack, except at the peaks; the 1 % lows rise in all three scenes (5 to 17 %).
- Profiled game with the jar (`.bench/results/2026-12-07-1923`): `Class.forName` in 0 % of the render thread's samples at the spawn (two rounds) and the peaks, against 7.0 % in the profile of 2026-12-06 (FancyMenu's `isMCEFLoaded` 3.2 %, JourneyMap's `isInstanceOf` 3.8 %).

- After the review's fixes, a short game with the rebuilt jar logged both patches applied again.
- `uv run tools/check.py`: 7 steps passed on the final tree, 11 unit tests.

## Not verified

- A game where a patch does not fit (another version of FancyMenu or JourneyMap): the shape check's unit tests stand in for it.
