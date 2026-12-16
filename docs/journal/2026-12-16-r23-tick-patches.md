# R-23.3: Tick's patches of the render thread

Subject: the patches of R-23's reading (`2026-12-15-r23-render-thread.md`) whose code the server thread runs too, in Heatsink: Tick (ADR-001). Validated by the user on 2026-12-15 ("go 1, 2, 3"). Written against the versions Wildcrest ships (2026-12-16): Accessories 1.1.0-beta.53, Better Combat 2.3.2, Frostiful 2.3.1. The shares below are R-23's reading of the render thread (games `2026-12-15-1617`, `-1735`, `-1748`), the removable parts estimated from the bytecode, nothing measured yet: the measure is R-23.4, with Render's patches (ADR-018).

## Accessories: the slot check kept yes for 50 ms

`AccessoriesCapabilityImpl.getHolder`, behind every question about an entity's accessories (the capability, its containers, an equipped item; Accessories' cosmetic lookup in each `getItemBySlot`), asks `isEntitySlotsValid` of a holder not loaded from a tag: a key boxed from `Objects.hash(uuid, entity.hashCode())`, then a read of a static Guava cache, one per side, which keeps only yes, 30 s after its last read (`expireAfterAccess`). 2.46 % of the render thread in one game, out of Accessories' 5.1 %.

- `AccessoriesKeptSlotsCheckMixin` redirects that call. A yes of the mod is kept on the capability, an immutable `SlotsCheckYes`: the entity's UUID (by identity) and hash, the time, and the count of the cache's emptyings. While all four hold, for 50 ms, the yes is given again without the mod. A no is never kept: the mod's check runs and sets the slots up again.
- The capability is a field of the entity (`LivingEntityMixin.getOrCreateAccessoriesCapability`), so the yes lives and dies with it (ADR-019). The Fabric API lookup of Accessories makes a new capability on each call: no yes is kept there, the mod answers.
- Parity: the mod's key is made of the UUID's hash and `Entity.hashCode`, the entity's id in 1.21.1; the same UUID object and hash give the same key. Within 50 ms of the mod's yes, its entry is still in the cache, read at that yes or later: the mod answers yes. `clearValidationCache` is the only method that empties the caches (read in the jar, not checked by the plugin); two injectors count each emptying, at its start and after its `invalidateAll`, and a yes holds the count read before the mod answered, so a yes given while another thread empties the cache is stale after it.
- Kept: a kept yes does not read the mod's entry, whose 30 s expiry then comes at most 50 ms earlier than in a game without the patch. An entity asked nothing for 30 s is checked again either way; differently only if no question falls in those 50 ms, and the answer differs only for slots out of step with the mod's data, which the check then sets up again.
- The mod's private check is called through a method handle (`AccessoriesSlotsCheck`): at most once per entity in 50 ms, about once a tick, which ADR-019 allows; its hot path, the kept yes, reads the capability's fields.
- Parity switch: with `HEATSINK_TICK_VERIFY=1`, each kept yes is also asked of the mod and compared.
- Kept: that only `clearValidationCache` empties the caches is read in the jar; a version that invalidated one entity elsewhere would still fit the shapes, and a kept yes would outlive that invalidation by up to 50 ms. Core has no shape that says a field is touched nowhere else.
- Kept: if another mod's mixin kept the emptying's two injectors from landing while the redirect did, the plugin's warning would say that part runs the mod's own code, where a kept yes would outlive each emptying by up to 50 ms. Both land wherever `clearValidationCache` keeps its shape, which the redirect's landing does not prove.
- Kept: the order of the redirect's steps (the epoch read before the mod answers, a no never kept) is in the mixin, which no unit test reaches; a static method would need the capability and the holder passed through a lambda on each miss (ADR-019).
- Ruled out by R-23.1: `getFirstEquipped` and `getAllEquipped` have no exact lever, the stacks change in place.

## Better Combat: the weapon lookups only for the off hand

Better Combat's handler `getEquippedStack_Pre`, merged at the head of `Player.getItemBySlot`, looks up the weapon attributes of the stacks in both hands (`WeaponRegistry.getAttributes`: the stack's component, a map, the item's registry name, another map) for any slot, and uses them only for the off hand: it hides the off hand's item while a two-handed weapon is held. 0.46 % of the render thread.

- `BetterCombatOffhandWeaponsMixin`, through MixinSquared, redirects the two reads of the hands' stacks (`Inventory.getSelected`, `offhand.get(0)`): for any slot but the off hand they answer null, for which the lookup answers null at once (the start of `getAttributes(ItemStack)`, a shape), the handler's flags stay false, and it ends where its test of the slot sends any other slot.
- First written as a redirect of the lookup itself, the mod's own lookup called through a method handle for the off hand, and its `WeaponAttributes` returned as `Object` through `@Coerce`; it applied in the first game below. The off hand is asked often, and ADR-019 keeps method handles off such paths: the reads of the stacks need neither, and replaced it before the second game.
- Not removed: the handler's two casts of the player to Better Combat's accessor interface, which come before the reads (ADR-019 notes such casts walk the player's 47 interfaces).

## Frostiful: the block underfoot read only with skates

Frostiful's handler `updateIsIceSkating`, merged at the end of `LivingEntity.aiStep`, reads the block under the entity (`getBlockPosBelowThatAffectsMyMovement`, which reads the supporting block and its tags, then `getBlockState`), sets skating to that block being ice, a skating pose and skates on, hands the block to the walking penalty, and to the stop effects while skating. 0.53 % of the render thread in one game, of which 0.30 the position and 0.10 the block; 0.39 % of the server thread.

- `FrostifulNoSkatesMixin`, through MixinSquared, redirects the position: it asks the skates first (Frostiful's own `frostiful$isWearingSkates`, merged into `LivingEntity` and read by `@Shadow`, ADR-019) and, without them, hands back a position no entity has (`FrostifulSkates.NOWHERE`, by identity); a second redirect gives air for that position instead of reading it.
- Parity: without skates the handler sets skating to false whatever the block (`ice && pose && skates`), the walking penalty is set only on the ground with skates, and the stop effects run only while skating, a bit of a component that keeps the value it is given. The block decides nothing, and the pose test, skipped on air, only reads. The shapes hold the handler, the penalty, the skates, the skating flag, the component and the pose test.
- Kept: the skates are now asked once more of every entity at each tick: twice for an entity on the ground, where the penalty asks them again, once for one never on the ground (a fish, a flyer), which the mod never asked. A read of the feet's stack; for a player or a mob it runs the handlers of `getItemBySlot`, Accessories' cosmetic lookup and Better Combat's among them, both patched here. In the profile the penalty, which asks them, was 0.03 % of the render thread and 0.09 % of the server thread; R-23.4 measures the balance.

## Core's tests of the patches

- A mixin on a mod's own method reaches that mod's classes, which Heatsink does not compile against, as `Object` through `@Coerce` (Accessories' capability and holder). `PatchesMatchMixins` accepts a redirect's parameter marked `@Coerce` that is `Object` where the call or the method takes another mod's class; only a redirect's was proven in game.
- A handler merged into a game class calls its own mixin class's members (Frostiful's position read), which Mixin makes calls on the game class when it merges the handler. A redirect of such a call is found in the handler's shape under either owner.

## Verified

- Unit tests (`.\gradlew.bat build` in `mods\tick`, `HEATSINK_MODS_DIR` on Wildcrest's mods folder): every shape fits the pack's jars, `ShapesFitTargetModsTest` run and not skipped. New: `SlotsCheckYesTest` (4).
- Each new test seen failing, by planting in a copy: the receiver of Accessories' redirect without `@Coerce` (the parameters' test failed); the kept yes one nanosecond longer, compared by UUID value, without the epoch (three of `SlotsCheckYesTest`); the cache's 30 s read as 31 in the shape (the shapes' test failed); the fixture without the merged owner (two tests failed on Frostiful's redirect); Better Combat's second redirect named by no landing (`everyInjectorOfAMixinIsOneItsPatchNames` failed); the lookup's start read as `IFNULL` (the shapes' test failed).
- The check: 10 steps passed.
- In game, one play game on A2 (2026-12-16 14:39, `.bench/results/2026-12-16-1439` of the instance, `--without-mod heatsink_tick --add-mod` the branch's jar, `HEATSINK_TICK_VERIFY=1`, not a row): `patched accessories 1.1.0-beta.53+1.21.1`, `patched bettercombat 2.3.2+1.21.1` (its first version), `patched frostiful 2.3.1+1.21.1`, no warning of Heatsink, the game's steps all done (7.2 min, the GPU in P0 9/9). Mixin took the `@Coerce` parameters. Accessories' kept yes was compared to the mod's own answer 24.6 million times, the two threads together, `different 0`.
- In game, a second game with Better Combat's final version (14:53, `.bench/results/2026-12-16-1453`, the same options): the same three lines, no warning of Heatsink, the steps all done (7.3 min, P0 9/9), Accessories' kept yes compared 25.1 million times, `different 0`.

- Commits: `f5ac7ff` (Core's tests), `6453c19` (the patches), `515a2de` (the docs); PR 24, merged on 2026-12-16.

## The review

By an agent without the context, given the diff and the rules. Nothing found against parity in the versions read: the shapes and the redirected calls, `Entity.hashCode` as the id, the capability on the entity, the two-step epoch, `getAttributes(null)`, the skates' slot, the mixins of both mods on both sides were checked in the jars. Fixed: the fixture took `@Coerce` for any injector, now a redirect's only; Frostiful's extra skates asked, understated above; a test comment that said an equal UUID could give another key; two tests that could not fail (a constant, the epoch's increment, which also logged the method handle's failure in every unit run), removed; the log line of a method handle not found now says the game stops. Kept, above: Accessories' caches emptied elsewhere, the emptying's injectors, the redirect's order out of the unit tests, the 50 ms earlier expiry.

## Measured (R-23.4)

With Render's four, one profiled game before and after (`2026-12-16-r23-measure.md`), each patch's share removed: Accessories 2.8 points of the render thread and 0.4 of the server thread, Frostiful 0.65 and 0.25, Better Combat 0.39 and 0.07; each above ADR-018's 0.3 % on the render thread. Frostiful's extra skates read stays at 0.09 % of the server thread: the patch wins on both threads.
