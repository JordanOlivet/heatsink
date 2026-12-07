# ADR-008 — MixinSquared, inside Tick's jar, to patch other mods' mixin handlers

**Date**: 2026-12-07 · **Status**: accepted · **Amends**: ADR-007 for Tick's patches: their injectors are not required, and a handler is targeted by name

Heatsink: Tick's patches change code that other mods add to Minecraft's classes with their own mixins: Extra Spell Attributes' handler on `LivingEntity.getHealth()`, apoli's on `AttributeInstance.getValue()`. Once merged, those handlers carry names Mixin builds at run time (`handler$hga000$extraspellattributes$getHealthDissolution`), which no injector can name ahead of time. MixinSquared, by Bawnorton (MIT), resolves them: an injector annotated `@TargetHandler(mixin = <the other mod's mixin class>, name = <its handler>)` with `method = "@MixinSquared:Handler"` lands in that handler, whatever its merged name. Heatsink's mixins on those classes take priority 1500, above the default 1000 of the mods they patch, so the handlers are merged before them.

Tick includes MixinSquared in its jar (`include`, version 0.3.4, `mixinsquared_version` in `mods/tick/gradle.properties`): Fabric loads the newest copy any mod brings. Eleven of Wildcrest's mods bring one, three of them 0.3.4 or later, one 0.3.5-beta.2, which is the copy Wildcrest's games load. The library is fetched from the mirror its README names (`maven.enjarai.dev/mirrors`): its author's repository was down when this was written, and Gradle stops at an answering repository's error instead of trying the next.

ADR-007 holds, with three changes for these patches:

- The shape a patch relies on is the start of the handler, every instruction of it in order, with where each branch leaves (`Shape`), and the start of any other method its reasoning rests on (the lambda apoli filters with): a single call left too much room, an `||` in place of an `&&` or another field read would pass. `ShapesFitTargetModsTest` holds the shapes against the targeted jars where they are (`HEATSINK_MODS_DIR`).
- The injectors are not required (`require = 0`): the plugin reads the other mod's mixin class, not whether that mixin was merged, and another mod can cancel it. The plugin checks in `postApply` that the merged handler calls the patch's injector, logs `patched ...` only then, and a warning otherwise; the game starts either way.
- MixinSquared finds a handler by its name alone, ignoring letter case and the descriptor. The plugin reads the handler by name and descriptor in the other mod's class, and `PatchesMatchMixinsTest` ties each injector's parameters to that descriptor; neither handler has an overload today.

A patch that needs another mod's value reads it once by name; when that fails it steps aside for the rest of the game, with one warning, and the other mod's handler runs as written (`ForeignField`, `ApoliPowers`). In that case the plugin's `patched` line still shows: the warning that follows it says the patch steps aside.

Rejected: rewriting the merged handlers' bytecode ourselves after the other mods' mixins applied (finding them by name suffix, checking and changing their instructions): MixinSquared does that targeting already, is used by many mods, and keeps the patches written as ordinary injectors.
