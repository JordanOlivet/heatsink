# 2026-12-07 — R-2: server tick costs at Wildcrest's spawn

## Plan

Goal: take off Wildcrest's server tick the work Extra Spell Attributes and apoli repeat on each health and attribute read (Wildcrest's R-5.6). Validated by the user on 2026-12-07, without a report to the mods' authors.

What the profile shows (Wildcrest `.bench/results/2026-12-07-1923`, four measures at the spawn, 2451 server thread samples): apoli in 12.9 % of them, Extra Spell Attributes in 6.2 %. The two largest entry points:

- Extra Spell Attributes' handler on `LivingEntity.getHealth()`: 5.4 %, of which 2.3 % is apoli's attribute handler called from it.
- apoli's handler on `AttributeInstance.getValue()`: 5.3 % in all, 3.0 % outside Extra Spell Attributes' calls (Minecraft's attribute supplier, Additional Entity Attributes, Thermoo).
- Smaller, left for later: apoli's `updateItemStackHolder` (1.9 %), its handler on `Entity.getType()` (1.7 %) and on `AttributeMap` (1.0 %).

The contract, read from the jars Wildcrest ships (both MIT):

- Extra Spell Attributes 1.6.0, `com.extraspellattributes.mixin.LivingEntityMixin.getHealthDissolution(CallbackInfoReturnable<Float>)`, an injector on `getHealth()`: when `getAttributeValue(DISSOLUTION) > 0` and `hasEffect(DISSOLUTIONEFFECT)`, in that order, it sets the returned health to the maximum health (or 0 when the health was 0 or less). The attribute read goes through apoli's handler; the effect check is a map look-up, and the effect almost never there.
- apoli 2.12.0-pre.3 (inside Origins 1.13.0-pre.3), `io.github.apace100.apoli.mixin.EntityAttributeInstanceMixin.apoli$modifyAttribute(double)`, a `@ModifyReturnValue` on `getValue()`: it lists the owner's `ModifyAttributePowerType`s (`PowerHolderComponent.getPowerTypes`), keeps with a stream those whose attribute is this one (by reference), flattens their modifiers into a list, and returns the value as it is when that list is empty; otherwise it applies them.
- MixinSquared 0.3.4 (in eleven of Wildcrest's mods): a Fabric mod that sets itself up; `@TargetHandler(mixin, name)` with `method = "@MixinSquared:Handler"` places an injector in another mod's merged handler.

Approach:

- T1: an injector at the head of Extra Spell Attributes' handler ends it when the entity lacks the dissolution effect. The handler acts only when both conditions hold and neither has a side effect, so the health is the same; the attribute read, and apoli's cost behind it, are skipped.
- T2: an injector at the head of apoli's handler returns the value as it is when none of the owner's ModifyAttribute power types targets this attribute (one of the cases where apoli returns it as it is); in every other case apoli's handler runs as written.
- MixinSquared included in Tick's jar (ADR-008); the plugin applies a patch only while the other mod's handler makes the call the patch relies on (ADR-007); the other mods' values are read by name (`ForeignField`, method handles in `ApoliPowers`).

Test levels: unit tests for the shape check, the tie between mixins and patches, apoli's rule and the field reader; the end-to-end proof is Wildcrest's play bench and a profiled game (ADR-006).

Risks: a getHealth() called before the entity's effects map exists would now read it first; the original read the attribute map first, which LivingEntity creates after that map, so the original would have failed earlier. The patches' priority must stay above the patched mods' (both at the default 1000).

## Done

- `Patch` and `HeatsinkTickMixinPlugin` (the plugin reads the other mod's mixin class), `ForeignField`, `EsaDissolution`, `ApoliPowers`, the two mixins, MixinSquared in the build (from its mirror: its author's repository answered HTTP 530), ADR-008.
- Unit tests, 12, each seen failing on a planted bug and passing once it was removed: the shape check fitting any handler, ignoring the handler's name, never seeing the call; a mixin naming another handler; a mixin listed without an entry; apoli's rule comparing with `equals`, always or never answering "none"; the field reader not keeping its value, not checking its type, throwing on a missing class. One plant first failed to compile (Error Prone refuses an ignored `hashCode()`), so its results were stale; it was planted again another way.
- In game (a short game on Wildcrest's template world with the jar added): `patched extraspellattributes 1.6.0+1.21.1: ...` and `patched apoli 2.12.0-pre.3+mc.1.21.1: ...` in the log, the scenario run to its end, no error from Heatsink, 837 error lines against 903 in a game without it.

## Verified

- Measured (ADR-006), one game each, back to back on A1, Render's jar in both, the GPU in P0 in 9 measures of 9 (Wildcrest `docs/perf.md`, play table):

| Scene | Render alone: tick (95th percentile) | Render and Tick |
|-------|---------------------------------------|-----------------|
| spawn | 23.7 ms, rounds 22.3 to 26.3 (31.6 to 38.3) | 20.5 ms, rounds 19.7 to 20.6 (25.3 to 27.5) |
| forest | 18.3 ms | 16.8 ms |
| peaks | 17.1 ms | 18.4 ms |

  At the spawn, the busiest place (about 185 entities within 96 blocks), the tick falls by 13.5 % and the rounds do not overlap; the forest and the peaks, with fewer entities, stay within their noise. The frame rates stay the same, as expected of a server patch.
- Profiled game with both jars (Wildcrest `.bench/results/2026-12-07-2123`, 2078 server samples at the spawn): Extra Spell Attributes' health handler in 1.0 % of them (5.4 % before), apoli's attribute handler 1.1 % (5.3 %); Extra Spell Attributes in all 2.1 % (6.2 %), apoli 9.0 % (12.9 %). What is left of apoli is mostly its `updateItemStackHolder` (3.6 %), its type tag handler (1.1 %) and its attribute map handlers (0.9 %).

## Not verified

- A game where a patch does not fit (other versions of Extra Spell Attributes or apoli): the shape check's unit tests stand in for it.
- A dedicated server: the patches run on the integrated server of a single player game; their code is the same on a dedicated server.
