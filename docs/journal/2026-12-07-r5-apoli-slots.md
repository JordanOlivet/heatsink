# R-5: apoli's slot walk on each living entity's tick

## Plan

- **Goal**: take off the part of apoli's item stack holder update that repeats for nothing. It ran in 3.6 % of Wildcrest's server thread at its spawn, with Heatsink: Render and Tick 0.1.0 installed (profile of 2026-12-07, 21:23).
- **Approach**: apoli's `InventoryUtil.forEachStack` starts by walking the set of every slot number that `getAllSlots` returns, through `Iterator.next`, which boxes each number; most of them lie past `Integer`'s small value cache. That set is filled once, at its first read, from the game's slot ranges, and only read after. A `@ModifyExpressionValue` hands the method a read-only copy of the set, whose numbers are boxed once. The copy is made again when apoli hands another set, or the same one with another size. The rest of the method (the hotbar slot it skips, each slot's stack, the power inventories) stays as it is.
- **Where it applies** (ADR-007): only while `forEachStack` starts by walking that set that way, and `getAllSlots` fills the set only when it is empty. This is the first Tick patch of a mod's own method, not of its mixin handler (ADR-010): no MixinSquared, and the plugin's postApply check accepts the method's own name.
- **Test level**: unit (the copy: same numbers, same order, boxed once, made again when the set changes, read-only; the plugin's check on a mod's own method; the patch entry against its mixin), and the shapes against apoli's jar (`ShapesFitTargetModsTest`, with `HEATSINK_MODS_DIR`). In game: the log line, then Wildcrest's play bench before and after, and a profile (ADR-006).
- **Risks**: another caller mutating the set apoli returns (none: `getAllSlots`' four callers in `InventoryUtil` only read it); a refill of the set with other numbers of the same size (`getAllSlots` fills it only when empty, which the shape checks; that no other method writes it was read in the jar and is not checked at run time); a copy taken while another thread fills the set at its first read (a copy that does not hold each number of the set once is not kept: the set is walked as it is, with a warning).
- **Expected gain**: about 1.3 % of the server thread at the spawn, the iterator's share. The loop's own reads (each slot of each entity) and the power inventories' stream stay.

## Contract read

From apoli 2.12.0-pre.3, inside Origins 1.13.0-pre.3, the version Wildcrest ships:

- `LivingEntity.baseTick` carries apoli's handler `updateItemStackHolder`, which calls `InventoryUtil.forEachStack(this, stack -> stack.apoli$setEntity(this))`.
- `forEachStack(Entity, Consumer)`: the selected hotbar slot, then for each number of `getAllSlots()` (`IntSet.iterator()`, `Iterator.hasNext`, `Iterator.next`, `Integer.intValue`), the entity's `getSlot(number).get()`, given to the consumer when not empty; then the stacks of each power inventory, from a stream of the entity's power types.
- `getAllSlots()`: the private static `ALL_SLOTS`, filled from `SlotRanges.getSlotRanges()` when empty, returned as it is. `ALL_SLOTS` is read nowhere else; the four calls of `getAllSlots` are in `InventoryUtil` and only iterate or stream it.

## The second lead, not done

The second patch planned with this one, apoli's attribute container handler `setAttributeInstanceOwner` (1.2 % of the server thread at the spawn), rested on a wrong reading: its cost is not the `WeakReference` it makes for each attribute instance, but `ThreadLocal.set`. apoli keeps the owner of each entity type's shared attribute supplier in a `ThreadLocal`, and sets it on each attribute read; its type tag handler `modifyTypeTag` does the same on each `getType` (1.2 %). Setting only when the value differs would replace a `set` with a `get`, which shows in the same profile at about half the cost of the `set` (18 samples against 30): the gain is not known without a measure. Left to the user's decision.

## Done

- `FrozenSlots`: the read-only copy, its numbers boxed once, kept while apoli hands the same set with the same size; a copy that does not hold each number of the set once is not kept (the set is walked as it is, with a warning).
- `ApoliInventorySlotsMixin`: a `@Redirect` of `forEachStack`'s call to `getAllSlots`, `getAllSlots` shadowed; its `Patch` entry checks the start of `forEachStack` and all of `getAllSlots`.
- The plugin's `postApply` check accepts a mod's own method; `PatchesMatchMixinsTest` ties such a patch to its mixin's target, method and `@At` call, and fails on a MixinExtras injector (ADR-010).

## Review

An agent without this session's context reviewed the diff:

- A copy taken while another thread fills the set at its first read could miss numbers yet have the final size, and be kept for the whole game: such a copy is no longer kept (test `aCopyThatMissesNumbersIsNotKept`, seen failing with the check removed).
- The shape cannot prove that no other method writes the set: said in the plan's risks and in the plugin's comment.
- `CLAUDE.md` said Tick patched only handlers: it follows, with ADR-010.
- Two log lines spoke of a handler for every patch: they name the method now.
- `PatchesMatchMixinsTest` did not check the injector's `@At`: it does (seen failing with another call named).
- The binary-search `contains` had no caller: gone.
- Left as they are: no test ties a static injector to a static target (Mixin refuses the mismatch at start, as for any mixin); `ShapesFitTargetModsTest` skips every patch when one targeted class is missing from the folder (older code, not this subject's).

Found after the review, in game: the first version injected with MixinExtras' `@ModifyExpressionValue`, which MixinExtras applies after every mixin of the class, past the plugin's `postApply`. The patch ran, yet the log said `the patch's injector did not land`. It is a Mixin `@Redirect` now; `eachInjectorIsOneOfMixinsOwn` was seen failing on the first version.

## Verified

- Unit tests and the shapes against Wildcrest's apoli (`HEATSINK_MODS_DIR` set): 30 tests, none failed. Each new test was seen failing once, on a bug planted and removed (`FrozenSlotsTest`'s seven, the own-method case of `HandlerCallsInjectorTest`, the target and `@At` checks of `PatchesMatchMixinsTest`, the new shape in `ShapesFitTargetModsTest`).
- `uv run tools/check.py`: 7 steps passed.
- In game, Wildcrest with the released Render 0.1.0 and this Tick jar, 2026-12-07 23:57: `patched apoli 2.12.0-pre.3+mc.1.21.1: apoli's item stack links, on each living entity's tick, walk the slot numbers without boxing them`, no warning from the copy.
- Wildcrest's play bench (its `docs/perf.md`), against the released Render and Tick 0.1.0: the spawn's tick 20.9 ms (rounds 19.5 to 26.0), 20.2 with the first version, 19.0 with this one (rounds 18.3 to 20.5): within the noise, as expected of about 1 % of the server thread. The profiled game, with the first version: apoli's item stack holder update in 2.1 % of the server thread's samples over the whole game, against 3.0 % with Tick 0.1.0.

## Not verified

- The profile of the final `@Redirect` version: the measured profile is the `@ModifyExpressionValue` version's, which ran the same copy.
- A dedicated server.

## Version

Released as Tick 0.1.1, not 0.2.0 as ADR-009 asks of a patch added: the user's call on 2026-12-08, the patch being too small for a minor version (about 1 % of the server thread at Wildcrest's spawn, within the tick's noise). An exception to ADR-009, not a new rule: the next patch added is a minor version again, unless an ADR says otherwise.

## Released

On 2026-12-08, the tag `tick/v0.1.1` on `0ed2ac2`: the release run's four jobs succeeded (prepare, build, publish, GitHub release), its publish job logged `Successfully published the assets to CurseForge, Modrinth`, and the GitHub release holds `heatsink_tick-1.21.1-0.1.1.jar`, not a pre-release. Its generated changelog lists the patch and the two fixes made to it before it was ever released.

Not verified: the version's pages on the stores, and the 0.1.1 jar in a game (the jar verified in Wildcrest was built from the same code, at version 0.1.0).
