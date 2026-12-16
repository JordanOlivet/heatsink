# R-23.2: Render's patches of the render thread

Subject: the patches of R-23's reading (`2026-12-15-r23-render-thread.md`) whose code runs on the client alone, in Heatsink: Render, on Heatsink: Core (ADR-020). Validated by the user on 2026-12-15 ("go 1, 2, 3", Cosy Critters first). Written against the versions Wildcrest ships (2026-12-16): Cosy Critters 0.3.3, Cobblemon 1.8.4 with ModernFix 5.25.1, Wavify 1.5.0, Atmosfera 2.7.2. The shares below are R-23's reading, the removable parts estimated from the bytecode, nothing measured yet: the measure is R-23.4, with Tick's patches (ADR-018).

## Cosy Critters: the moths looked for by day

`CosyCritters.trySpawnMoth`, static, runs for each block the client animates (about 1300 a tick, 2.55 % of the render thread). Its order: the moth option, the moth count, the block's biome looked up and tested against the overworld's tag, then `Util.isDay`, which returns by day, then the block light, the sky, the spawn. Nothing is drawn or changed before the night test.

- `CosyCrittersMothMixin` redirects the biome lookup: by day it hands back a holder in no tag (`Holder.direct(null)`, whose `is(tag)` is false in 1.21.1), the overworld test fails and the method returns where the night test would have. At night the mod's own lookup runs, with one more read of the day time.
- `MothHours.isDay` is the mod's expression on the same value (`dayTime() % 24000 < 13000`, on a long). The patch holds the shape of `Util.isDay` (`alsoRestingOn`) and of the method's start up to its night test.
- A `@Redirect` rather than an `@Inject` that cancels: no callback object on each of the 1300 calls (ADR-019).

## Cobblemon with ModernFix: the 2D item models kept

Cobblemon's handler `cobblemon$overrideItemModel`, merged into `ItemRenderer.render`, asks the model manager for a 2D model (Poke Balls, Pokedexes, TMs, wearables, in a menu or a frame) and, unless it is the model it was given, draws again with it, which runs the handler once more. ModernFix's dynamic resources bake that model on each request (`loadBakedModelDynamic`: baked, then taken out of `bakedTopLevelModels`): two bakes for each item drawn. 1.65 % of the render thread.

- `CobblemonKeptItemModelMixin`, through MixinSquared (now embedded in Render's jar, the release Tick embeds), redirects that call: the model is kept on the item renderer by its location (`StampedMemo`), and dropped when the model manager's missing model changes, which is baked again at each reload. Off the render thread the call goes to the manager.
- Parity: a kept model is the one a new bake gives. Cobblemon tests it against the model it was given (`equals`, else the particle sprite's name and size) and draws with it; the second pass of the handler now finds the same object, where it found an equal sprite before: the same branch. ModernFix's client integrations (`onBakedModelLoad`) run once per reload for those models instead of once per draw.
- It rests on the call alone (`Shape.calling`): a kept answer of `getModel`, the same wherever the handler asks it. The 3D path (`cobblemon$getItemModel`) was not read for the same cost; not patched.

## Wavify: the river test asked once per biome

`RiverSpawner.findCandidates` walks, every ten ticks, the water columns within the river wave radius (up to some 9850), and asks `RiverFlow.isRiverWater` of each: the column's biome, then its eight neighbours' at the same height, the neighbours mostly shared with the next columns. 2.35 % of the render thread, its walks some 4 ms on two frames a second.

- `WavifyRiverMemoMixin` redirects that call in the walk to `RiverMemo`, which keeps each position's answer (a fastutil map on the game's packing of a position) and is cleared by an `@Inject` at the walk's head. `LevelRiverBiomes` is `WaterBiomes.isRiver`: the game's river tag or the Fabric convention's.
- Only the walk's call is patched: Wavify's scan threads call `isRiverWater` too, and the memo is the render thread's, a field of the spawner.
- Parity: biomes do not change during a walk (chunk updates run on the render thread between ticks); the candidates, their number and order are the mod's, which `spawn` draws from. The patch holds the shapes of `isRiverWater` and `isRiver`, computed again here.
- Ruled out by R-23.1, not exact: reading `WaterHandler.riverWaters`, testing `isSurfaceWater` first.

## Atmosfera: the order of its settings, its translations kept

`AtmosphericSound.getVolume`, for each of Atmosfera's forty ambient sounds each tick, reads `ConfigModifier.getModifier`, which reads `AtmosferaConfig.volumeModifier`: a `TreeMap` ordered by `Comparator.comparing(lambda$static$0)`, the lambda `I18n.get(id.toString())`, the identifier's text translated in the game's language. Each lookup compares some six times, so translates twelve times, each translation a `String.format`. The subtitle settings' map, `showSubtitle`, has the same order. The estimate, about 0.25 % of the thread, is under ADR-018's line of 0.3 %; written on the user's word (2026-12-16), its share measured with the others in R-23.4.

- `AtmosferaKeptOrderMixin` redirects both `Comparator.comparing` calls of the static start to `TranslatedIdOrder`: the same comparison of the same texts, each kept by identifier (`KeptTextOrder`, on `StampedMemo`) until `Language.getInstance()` changes. The language manager sets it and I18n's language together at each reload, and a language's translations do not change. Off the render thread each text is made again.
- Parity: `TranslatedIdOrder.text` is the lambdas' body, the same calls in the built jar; the maps find the same entries in the same order. The patch holds the shapes of the static start up to its two maps and of the bodies of `lambda$static$0` and `lambda$static$1`. A shape's token for `INVOKEDYNAMIC` does not name the lambda: that each map is given one of those two was read in the jar, not checked by the plugin. Each map's call is redirected by its own ordinal, which the start's shape places, so a comparison a later version adds after them is left alone.
- Ruled out: keeping each sound's volume, which needs to know when the map changes: five calls write it (`read`, `loadedSoundDefinitions`, two in the configuration screen), and a write a later version adds would go unseen. The order needs nothing of the writes.
- Kept: after a language change the last language stays as the stamp until the next comparison, the next tick in a world.
- Kept: the order trusts a language's identity; a mod that made `ClientLanguage.getOrDefault` compute Atmosfera's keys would make it stale. None in Wildcrest does.

## Verified

- Unit tests (`.\gradlew.bat build` in `mods\render`, `HEATSINK_MODS_DIR` on Wildcrest's mods folder): 30 tests, `ShapesFitTargetModsTest` run and not skipped, every shape fits the pack's jars. New: `MothHoursTest` (3), `StampedMemoTest` (2), `RiverMemoTest` (5, Wavify's test against the memo on twenty random river grids, each position asked once a walk, the next walk asking again, the game's packing), `KeptTextOrderTest` (4, the order against `Comparator.comparing` on forty-four identifiers, each text made once, made again for another language and off the keeping thread).
- Each new test seen failing: in `MothHours` the day test with `<=`; in the Cosy Critters shape a constant of `isDay` changed (the shapes' test failed); in `StampedMemo` the clear removed; in `RiverMemo` five plants (the neighbours' test, the clear, the keep, two of the packing); in `KeptTextOrder` four (the order reversed, the keep, the stamp, the thread test); in the Atmosfera shape a lambda's array type changed (the shapes' test failed).
- The built jar: the mixins' calls remapped to intermediary (`class_638.method_30271`, `method_23753`, `class_1092.method_4742`, `method_4744`, `class_2477.method_10517`, `class_1074.method_4662`), the target `class_918`, MixinSquared and Core in `META-INF/jars`.
- The check: 10 steps passed, after the review's fixes.
- In game: one game of Wildcrest's play bench on A2 (2026-12-16 12:00, `--without-mod heatsink_render --add-mod` the branch's jar, the throwaway game before R-23.4's reference, not a row): the log has `patched cobblemon 1.8.4+1.21.1`, `patched cosycritters 0.3.3`, `patched atmosfera 2.7.2+mc1.21.1` and `patched wavify 1.5.0`, no warning and no error of Heatsink, the game's steps all done (7.2 min, the GPU in P0 9/9). That jar had Atmosfera's single redirect, before the second review's ordinals.

## The review

By an agent without the context, given the diff and the rules. Nothing found against parity: the shapes, the redirected calls, `Holder.Direct`, ModernFix's bake and its missing model baked again at each reload, Cobblemon's priority and Wavify's final level were checked in the jars. Fixed or recorded:

- `CLAUDE.md` and the ADRs said only Tick reaches handlers through MixinSquared: ADR-021, and `CLAUDE.md`'s architecture.
- Wavify's level was taken from the walk's first call for good, which only Wavify 1.5.0's final field makes right: the biomes are made again when another level comes.
- Cobblemon's redirect tested the model for null, which `getModel` never gives: removed.
- Kept: the last reload's models stay on the item renderer until Cobblemon's next 2D draw (ADR-021); ModernFix's per-bake log lines and its client integrations run once per reload for those models instead of each draw.
- Kept: if Wavify's head injection did not land while its redirect did, the plugin's warning would say that part runs the mod's code, where the memo would never be cleared. An injection at a method's head lands whenever the method is there, which the redirect's landing proves.

## The review of Atmosfera's patch

By a second agent without the context, on its two commits. Nothing found against parity: the shapes and lambdas in the jar, `I18n.setLanguage` and `Language.inject` called together and only by the language manager, `ClientLanguage`'s immutable map, the render thread set before the mods start, no use of the maps' comparator by Atmosfera. Fixed or recorded:

- One redirect took every `Comparator.comparing` of the static start, where the shape holds only its start: two redirects, by ordinal.
- The comments said the shape checks that both maps use the two lambdas, which a token for `INVOKEDYNAMIC` cannot say: reworded.
- Kept: a mod computing Atmosfera's keys in `ClientLanguage.getOrDefault`, above; `TranslatedIdOrder` itself has no unit test, the game's boundary, its calls the lambdas' (the built jar).

## The reload, in game

On the user's word (2026-12-16), Wildcrest's pack driven by hand in the bench's copy (its `tools/bench/session.py`, the pack's Heatsink jars left out and those of `main` added), A2: the bench world, a Poke Ball, a Great Ball and an Ultra Ball in the hotbar, the creative inventory open; Rehearsal's `reload`, which is F3+T, then the same shots once the reload was done (FancyMenu's `resource reload: FINISHED`, 34 s). The inventory's frame, its hotbar row with the three balls, is the same to the pixel before and after (0 of 424,320 pixels differ); the HUD's hotbar 18 of 19,600, the world seen through it. The log has `patched cobblemon 1.8.4+1.21.1`, no warning or error of Heatsink, no stack naming its code or Cobblemon's handler. The toast drawn during the reload, a Poke Ball, showed no fault either.

## Measured (R-23.4)

With Tick's three, one profiled game before and after (`2026-12-16-r23-measure.md`), each patch's share of the render thread removed: Cosy Critters 2.6 points, Cobblemon 2.0, Wavify 1.6, Atmosfera 0.37, each above ADR-018's 0.3 %. Atmosfera's two redirects by ordinal applied in that game (`patched atmosfera`).
