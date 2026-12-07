# ADR-010 — Tick patches a mod's own method too, its injector not required

**Date**: 2026-12-07 · **Status**: accepted · **Amends**: ADR-008, whose rules for Tick's injectors now cover a mod's own method as well as its handlers

Some of the server tick's cost is in a mod's own classes, not in a handler it merges into Minecraft's: apoli's `InventoryUtil.forEachStack`, walked for each living entity on each tick (R-5). Such a method has a fixed name, so Tick patches it as Render patches its targets (ADR-007): a mixin with `@Pseudo`, `@Mixin(targets = <the mod's class>, remap = false)`, and the method named with its descriptor, in the game's intermediary names. No MixinSquared, no priority above the targeted mod's.

Its injector is not required (`require = 0`), as Tick's handler patches are (ADR-008): the plugin applies the mixin only when the method still has the shape the patch was written against, then checks in `postApply` that the method calls the patch's injector, logs `patched ...` only then, and a warning otherwise. One rule for every injector of Tick: a patch that does not land leaves the game as it would be without it, instead of stopping it at start.

Tick's injectors are Mixin's own (`@Inject`, `@Redirect`...), never MixinExtras' (`@ModifyExpressionValue`, `@WrapOperation`...): MixinExtras applies those after every mixin of the class, past the plugin's `postApply`, whose check would then always say the patch did not apply. `PatchesMatchMixinsTest` holds it.

The `Patch` entry names the mod's class in place of a mixin class, and the method in place of a handler; `PatchesMatchMixinsTest` ties it to the mixin's target and its injector's method.

Rejected: requiring the injector, as Render does. The shape check reads the class as the mod ships it, before other mods' mixins (ADR-007's limit); a mod that changed the same call would then stop the game at start, where Tick's other patches would only step aside.
