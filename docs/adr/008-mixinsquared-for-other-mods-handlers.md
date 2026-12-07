# ADR-008 — MixinSquared, inside Tick's jar, to patch other mods' mixin handlers

**Date**: 2026-12-07 · **Status**: accepted

Heatsink: Tick's patches change code that other mods add to Minecraft's classes with their own mixins: Extra Spell Attributes' handler on `LivingEntity.getHealth()`, apoli's on `AttributeInstance.getValue()`. Once merged, those handlers carry names Mixin builds at run time (`handler$hga000$extraspellattributes$getHealthDissolution`), which no injector can name ahead of time. MixinSquared, by Bawnorton (MIT), resolves them: an injector annotated `@TargetHandler(mixin = <the other mod's mixin class>, name = <its handler>)` with `method = "@MixinSquared:Handler"` lands in that handler, whatever its merged name. Heatsink's mixins on those classes take priority 1500, above the default 1000 of the mods they patch, so the handlers are merged before them.

Tick includes MixinSquared in its jar (`include`, version 0.3.4, `mixinsquared_version` in `mods/tick/gradle.properties`): Fabric loads the newest copy any mod brings, and eleven of Wildcrest's mods already bring 0.3.4 or later. The library is fetched from the mirror its README names (`maven.enjarai.dev/mirrors`): its author's repository was down when this was written, and Gradle stops at an answering repository's error instead of trying the next.

ADR-007 holds: the plugin reads the other mod's mixin class and applies a patch only while the handler still makes the call the patch relies on.

Rejected: rewriting the merged handlers' bytecode ourselves after the other mods' mixins applied (finding them by name suffix, checking and changing their instructions): MixinSquared does that targeting already, is used by many mods, and keeps the patches written as ordinary injectors.
