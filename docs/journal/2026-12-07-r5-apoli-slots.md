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
