# R-21: the other mods' handlers merged into the entity tick

Subject: the other mods' handlers merged into `Entity` and `LivingEntity`, which R-8's cost map put at 27 to 31 % of the server thread; a profile handler by handler, then Tick patches where one repeats for nothing (ADR-008).

## Step 1: the handlers by their share

A tally of every merged handler frame (`handler$`, `wrapOperation$`, `wrapMethod$`, `modify...$`, `redirect$`) on the server thread, inclusive (the handler anywhere on the stack) and nearest the leaf, over the nine measured scenes of one profiled play game on A2 with the pack as it is (`2026-12-14-2243`, 1310 samples of the server thread, Wildcrest's template of 22:40; the pack's Tick, 0.1.1). R-8's play game on A1 (`2026-12-13-0135`, 5010 samples, Tick 0.1.1) gave the same order.

The large shares are wrappers, not costs: Aether's level and entity tick events (93 % and 77 % inclusive), Neruina's guard against a crashing entity (81 %) and Sparkweave's entity tick (77 %) wrap the whole tick, and their own frames run little (Aether 0.4 % of the thread in R-8's game). The handlers with a cost of their own, inclusive, on A2:

| Handler | Inclusive | Read in its jar |
|-|-|-|
| Fabric API's path node types (`PathfindingContext.onGetNodeType`) | 3.3 % | not read yet: 2.75 % of it is the block read it asks, 0.53 % its registry lookup |
| Cardinal Components' entity tick (`ServerLevel.tick`) | 3.2 % | no lever: it calls every mod's server-ticking components; its share is theirs |
| Soulslike Weaponry's living tick (`interceptTick`) | 3.1 % | a lever: the entity's stats looked up about five times a call, and a posture bound computed each tick that only its sign decides; a patch of the mod's own listener (ADR-010) |
| Thermoo's temperature tick | 3.1 % | a small exact lever only (three calls to an empty controller); skipping the temperature events would drop Frostiful's and Scorchful's effects |
| Tick's own patch of apoli's attribute handler (`noPowerForThisAttribute`) | 2.8 % | 2.6 % in the handler itself: the method handles' adapters and casts, called on each attribute read; to read |
| Friends and Foes' zombie horse event (`ServerLevel.tickChunk`, wrapped) | 2.7 % | no lever: it wraps the game's chunk tick, whose share it is |
| apoli's item stack holder (`updateItemStackHolder`) | 2.4 % | the slot walk Tick 0.1.1 already made unboxed; a new weak reference per stack per tick, skippable exactly, but its share in the profile is small |

How each was read: an agent read the five first handlers in their jars (`javap`); the shares under each handler (`readings/r21-under.txt` of the game) come from a second tally of what runs below it.

No handler holds a large share removable by a narrow patch: each costs 2 to 3 % inclusive, and what a patch would remove is a part of it. ADR-011's line is 1 % of the thread per patch.

## Step 2: Tick's own check of apoli's attribute powers

The probe (`AttributeTally`, merged later with its mixin on `AttributeInstance.getValue` and its reader of apoli's powers by name) counted every attribute read on the server thread in one play game (`2026-12-14-2304`): 32,372,240 reads in 5936 ticks, about 5450 a tick, 1 % by the player; 100 % of them of an entity holding no apoli power at all. The check (Tick 0.1.1's patch of apoli's handler) listed the owner's ModifyAttribute power types on each: two lists allocated, for none.

A fast path (`daffedb`, branch `feat/tick-apoli-no-powers`, its rule `holdsNoPower` tested and seen failing on a stub) reads apoli's component and answers at once when it is absent or its table of powers empty, as apoli's handler does. Profiled in one play game (`2026-12-14-2326`, the template of 23:22, a few ore tags apart from the game before): the check's share did not fall, 3.7 % of the server thread (46 of 1250 samples) against 2.8 % (37 of 1310) before. With so few samples the two differ by about one and a half times their noise; the fast path shows no gain, and is not proposed. Its samples all land on one bytecode of the merged handler, the boxing of the value it returns, inlined: the listing was likely already removed by the compiler's escape analysis, and the cost left is the read itself, about 60 ns for each of 5450 reads a tick (the injector's callback, the owner, the component lookup), which a per-read check cannot avoid.

What this shows about the measure: a profiled play game gives about 1300 samples of the server thread over its nine scenes (JFR's `profile` settings sample every 10 ms, and the server thread sleeps most of each tick). ADR-018's 0.3 % line is then 4 samples, below what one game can read; a share is readable to about 0.5 point at this count. Reading small patches needs more samples: a shorter sampling period in the bench's `--profile` (Wildcrest's `launch.py` passes `settings=profile`), or longer scenes.

## Step 3: the bench samples every 1 ms

Wildcrest's `--profile` now records with `method-profiling=max` (Java code sampled every 1 ms) and `maxsize=8g` (JFR's 250 MB default would drop the start of a long run): Wildcrest `044f58c` and `c5b23cc`, pushed, each flag held by a test of `tools/bench/test_profile_flags.py` seen failing first, the period read as 1 ms in a recording's active settings. The control game (`2026-12-14-2349`, the pack as it is, its Tick 0.1.1, the template of 23:46): 7948 samples of the server thread in the nine scenes, against 1310 at 10 ms, six times as many (JFR's sampler does not reach every thread each millisecond); the recording 95 MB, as before. A share of 0.3 % is now about 24 samples, readable to about a tenth of a point. The handlers keep their order (`readings/r21-handlers.txt`): Cardinal Components 3.7 %, Friends and Foes 3.0 %, Soulslike Weaponry 2.9 %, Thermoo 2.9 %, apoli's item stack holder 2.1 %, apoli's attribute handler with Tick's check 2.0 %, apoli's type tag 1.9 %, PassableFoliage's collision shape 1.9 %, Eternal Starlight 1.7 %, Fabric API's path node types 1.5 %. This game is the profile before the next patches of R-21.

Corrected: the games of steps 1 and 3 ran the pack's own Tick, 0.1.1 (the bench logs `left out of this bench: heatsink_tick-1.21.1-0.1.1.jar` when another jar replaces it), not 0.2.0; Tick 0.2.0's patches touch world generation only, not the server thread's entity tick.

## Step 4: apoli's entity type links

apoli 2.12.0-pre.3 (in Origins 1.13.0-pre.3) puts a handler on `Entity.getType` (`EntityMixin.apoli$modifyTypeTag`): when the type is one of its `EntityLinkedType`s, it calls `apoli$setEntity(this)`, which stores a new `WeakReference` to the entity in the type's thread local, for its type tag powers to read back (`apoli$getEntity`, the reference's `get`). It does so on every call, while a tick asks the type of one entity many times in a row. In the 1 ms control game it was 1.94 % of the server thread, all under `apoli$setEntity`: `ThreadLocalMap.set` 0.77 %, the method itself 0.68 %, the reference's allocation 0.28 %.

The patch (`ApoliSameEntityMixin`, an `@Inject` at the head of apoli's handler through MixinSquared, ADR-008; its logic `ApoliLinkedTypes`) returns the type as apoli returns it when the type already holds this very entity on the calling thread: every later `apoli$getEntity` gives the same entity. Its `Patch` holds the handler's whole body, held against apoli's jar by `ShapesFitTargetModsTest`. Tests: `ApoliLinkedTypesTest` (the same entity, another, none, an equal but distinct object), seen failing on a stub; `PatchesMatchMixinsTest` now compares a handler's Minecraft parameter types across the shape's intermediary names and the mixin's Mojang names, seen failing with a planted `Object` parameter.

Measured in one profiled play game at 1 ms (`2026-12-15-0007`, 8282 samples of the server thread, the template of 23:46, Tick 0.2.0 and this patch in place of the pack's 0.1.1), against the control game: apoli's handler fell from 1.94 % to 0.80 % of the server thread, 1.1 points removed. What stays is the check's read of the thread local (`ThreadLocalMap.getEntry` 0.40 %, `apoli$getEntity` 0.13 %), the injector's callback (0.10 %), and a store for another entity (0.07 %). Above ADR-018's 0.3 % line.

Set aside after reading (step 1's agent, then the 1 ms profile): Soulslike Weaponry's living tick, 2.8 % of the server thread, of which its posture bound's dimensions and logarithm (about 0.5 %) are skippable for a mob without posture only by reading its posture again and five of its fields by name; about 0.3 % net, for a patch of the mod's own method much larger than its gain.

Review (an agent without the session's context): no defect in the parity. It read apoli's `apoli$getEntity` and `apoli$setEntity` as described; the entity is strongly held during the call and a weak reference's referent is cleared for every reference at once, so the old and a new reference read the same; the thread local's only readers are apoli's tag proxies, and no other mod of the pack names `EntityLinkedType` or these methods (every jar read, nested ones included). Fixed after it: `PatchesMatchMixinsTest` maps a handler's Minecraft parameter types through an explicit table of intermediary to Mojang names, failing on a name missing from it (the first version read every Minecraft class as one; seen failing with a planted `Entity` parameter); the plugin's comment says that the two `EntityTypeMixin` methods were read in the jar, not checked by the shape; the BCLib-style misplaced comment of the attribute patch is back above its entry; a test that could not fail is gone. Left: `ApoliLinkedTypes.alreadyLinked` has no unit test (it reaches apoli by name); the game's `patched` line and the measured share stand in for it.

## Step 5: apoli's item stack links

apoli links every item stack of a living entity to it on each tick (`LivingEntityMixin.updateItemStackHolder`, through `InventoryUtil.forEachStack`): 1.79 % of the server thread in the 1 ms game with R-21.1 (`2026-12-15-0007`). The weak reference it stores per stack, which step 1's reading named, does not show in the profile; the cost is the walk. `forEachStack` tries every slot number of the game, about 113, on every entity (`getSlot`, the stack, empty or not), then builds a stream pipeline to list the entity's inventory power types, and walks theirs.

Two patches, both exact:

- **The walk keeps the equipment's numbers** for an entity whose class keeps the game's `LivingEntity.getSlot` (`LivingSlots`, the declaring class of `getSlot` read once per class). There a number gives a slot only where the game's private `getEquipmentSlot` maps it to a piece of equipment (98, 99, 100 to 103, 105); any other falls to `Entity.getSlot`, the empty slot, whose empty stack apoli skips. A class that overrides `getSlot` (the player, horses, villagers, chest boats, Supplementaries' plunderer) keeps every number. No mod of the pack injects into `getSlot` or `getEquipmentSlot` (every jar read, nested ones included; only apoli names `createEquipmentSlotAccess`, which is reached for the same numbers as before). The existing redirect of `getAllSlots` now takes the entity and returns the frozen copy's kept numbers, in the same order (`FrozenSlots.keeping`).
- **No listing of inventory powers for an entity that holds none** (`ApoliNoInventoryPowersMixin`, an `@Inject` before the pipeline's first call, cancellable; `ApoliPowerTable`): where apoli's component is absent, or is apoli's own with an empty table of powers, the list is empty and nothing follows it but the return.

The `Patch` shapes of both now hold the whole body of `forEachStack` (the first patch's held its start only), and the lambda that lists the power types.

Measured, one profiled play game each at 1 ms, the share of `updateItemStackHolder` in the server thread:

| | Game | Share | Of which |
|-|-|-|-|
| Before | `2026-12-15-0007` | 1.79 % | the walk's `getSlot`, hotbar test and equipment mapping about 0.9 %; the pipeline 0.19 % |
| The walk alone, its class check a `ClassValue` | `2026-12-15-0108` | 1.54 % | the class check 0.23 % (the `ClassValue`'s walk from the class to its entry, cold memory with hundreds of entities of many classes); the pipeline 0.30 % |
| Both patches, the class answers kept in an array (`ClassAnswers`) | `2026-12-15-0137` | 1.09 % | the redirect 0.05 %; the power check and its callback 0.08 % |
| The same after the review's fixes | `2026-12-15-0200` | 0.95 % | the power check and its callback 0.05 %; no warning of the slot check in the log |

0.7 to 0.8 point removed (1.09 % and 0.95 % in the two last games, the same code on the measured path). What stays is the equipment itself: the seven slots read (`Mob.getItemBySlot`, where Accessories hooks its cosmetic lookup, 0.28 %), the slot accesses made, and the villagers' and the player's full walks. The three games ran on three templates of the Quests session's changes (data and quest book), the scenes and the pack's mods the same.

Tests: `FrozenSlotsTest` (the kept numbers in the set's order, worked out once), `ClassAnswersTest` (the rule's answers with twelve classes at two places, the rule asked once for a class met before), `ApoliPowerTableTest` (no component, an empty table, a table with a power, a table that cannot be read), each seen failing on a stub. `LivingSlots` and the two readers of apoli reach the game and apoli by name: the game's `patched` lines and the measured shares stand in for unit tests.

Review (an agent without the session's context): no parity break in Wildcrest; it read the game's and apoli's bytecode and scanned the pack's 532 jars. Fixed after it, each with a test seen failing (a stub, or a planted bug):

- The claim that no mod's code is merged into the game's `getSlot` was only read in the jars. It is now also checked in the game: at a class's first entity, `getSlot` must give the empty slot for every number that is no equipment, or the class keeps every number, with a warning (`LivingSlots.keepsTheGamesSlots`). The rule on the class itself is `KeptMethod`, with its tests (a plain subclass, an override, a class under an override, a covariant override, a class outside the base).
- A class whose methods cannot be read (it names a type that is not there) keeps every number instead of failing the tick.
- `PatchesMatchMixinsTest` holds the parameters an injector in a mod's own method captures (seen failing with a planted `LivingEntity` parameter).
- `FrozenSlots.keeping` keeps the numbers of its last test, not of its first whatever comes after.

Left as it is:

- The cancel rests on apoli's component listing its power types from its table of powers alone, and on `getOptional` wrapping `getNullable`: read in the jar, said in the plugin's comment, not held by a shape, since a `Patch` holds the shapes of one class.
- A shape's `INVOKEDYNAMIC` token does not name the lambda it calls; the lambda has its own shape, but nothing ties the two.
- The slot check sees a class's behaviour at its first entity, not a later change by state in code merged into the game's `getSlot`; none exists in the pack.

## Step 6: the server thread read again at 1 ms

With R-21.1 and R-21.2 in, the two last 1 ms games (`2026-12-15-0137` and `-0200`, 16,024 samples of the server thread; 0.3 % is 48 samples) were read again, on the user's word: what the 1 % line and the 10 ms profiles had set aside may add up. Each sample goes to the mod code nearest its leaf, grouped by that mod's entry point, with the share of it that runs no game code below (the mod's own computing); wrappers around the whole tick, performance mods and Fabric's plumbing are looked through (`readings/r21-reread.txt` of the second game). 34.9 % of the thread has no mod code below the game's; the rest is spread over about forty mods, none above 3.8 % apart from Cobblemon's entities (12.5 %, of which its own code 2.3 %, the rest the game's `Mob.tick` under `PokemonEntity.tick`).

An agent then read nine of the largest units in their jars. What an exact patch could remove, by its estimate from the code, nothing measured:

| Unit | Share | What repeats | Lever | Removable |
|-|-|-|-|-|
| apoli, `PosePowerType.hasEntityPose` | 0.90 % | twice per entity per tick, from a client mixin merged into `Entity.tick`: an `Optional` built to compare one field with a pose | return the field's comparison at the method's head | most |
| apoli, the listing of power types for an entity that holds none (`getPowerTypes`, `hasPowerType`, `modify`, `ModifyTypeTagPowerType.doesApply`) | 1.1 % | an `Optional`, a lambda and two lists to find no power | one exit at the head of the static `getPowerTypes(Entity, Class, boolean)`, the funnel of the others, on `ApoliPowerTable` | about half |
| Eternal Starlight, `ESCommonHandler.onEntityTick` | 1.82 % | a list of the four armor pieces walked for each living entity, the armor attribute looked up twice | no walk when the four stacks are empty; the second lookup reads the first | up to half |
| AdditionalEntityAttributes (in Medieval Origins), `Support.getHitboxWidth` and `Height` | 1.1 % | six attribute instance lookups per entity per tick, one attribute read twice | keep the instances per entity | a quarter to half, with state on the entity |
| Soulslike Weaponry, `DespawnTimerData.getDespawnTicks` | 0.80 % | three lookups by key in the entity's data to read a zero, each tick | one lookup | a quarter |
| Thermoo, `TemperatureEffectsComponent.getSettings` | 0.59 % | a map lookup that gives the same object each tick | keep it per component | half, a heavy patch |
| Mekanism, `EventBusImpl.post` | 0.61 % | `computeIfAbsent` on each post | `get` first | a quarter |
| Accessories, `onLivingEntityTick` | 0.90 % | the holder read twice for an entity with slots | the second read from the first | a quarter, medium risk |
| PassableFoliage's two block state handlers | 3.14 % | nothing: a field read on a cold block state | none | none |
| Serene Seasons, `onIsRainingAt` | 0.59 % | nothing in dry weather | none | none |

Thermoo's effect predicates (1.2 %) build a loot context per call and depend on the entity's equipment: no exact lever. Seen in the samples and not read yet: Goblin Traders compiles a regular expression each tick to name its saved data (0.57 %, `Pattern.compile` under `GoblinTraderSpawner.get`). Tick's own check of apoli's attribute powers is still the largest unit of a mod's own code, 2.4 %, all in the handler itself; step 2's fast path was judged at 10 ms on 40 samples, and can be measured again at 1 ms.

Summed by those estimates, the exact levers read here would remove about 2.5 to 3 points of the server thread, in patches of 0.15 to 0.7 point each.

## Step 7: apoli's pose test, its listing of power types, and Tick's own attribute check

On the user's word, the three levers of step 6 with the least effort. Two became patches, with a rework of a third; one was dropped before any code.

**What the recorded samples bound.** Before writing, each lever's share was split in the two last games (16,024 samples): the pose test 0.90 %, all in the method itself; the listing of power types 1.46 %, of which the component's lookup 0.51 % stays and 0.95 % is the `Optional`, the lambda and the two lists; Soulslike Weaponry's despawn timer 0.80 %, of which 0.66 % is the first lookup in the entity's data, which no exact patch avoids: at most 0.14 % to remove, under ADR-018's 0.3 %, so it was not written.

**Why the pose test is slow: interfaces.** It starts with `instanceof` against an interface apoli's mixin adds to `Entity`. Java 21 answers a type test against an interface by walking the class's list of interfaces. A count over the pack's 8775 mixin classes (their `@Mixin` targets and the interfaces they implement): 48 interfaces added to `Entity`, 37 to `LivingEntity`, 47 to `Player`, 12 to `Mob`, 19 to `ItemStack`; a creature carries more than a hundred. Every mod's cast of an entity to one of its interfaces pays that walk. Java 23 answers it by a hashed lookup (JDK-8180450): the pack on a newer Java is a trial to propose, not a patch.

**A patch's other classes.** The reviews of steps 4 and 5 left "read in the jar, not checked" three times: a patch's reasoning rested on a method of another class than the patched one. `Patch.alsoRestingOn(class, shapes)` now holds those; the plugin reads each class and leaves the patch out when one no longer fits; `ShapesFitTargetModsTest` holds them against the jars. The patches of steps 4 and 5 got theirs (`EntityTypeMixin`'s two methods; the component's listing and `getOptional`).

**The listing of power types** (`ApoliNoPowerTypesMixin`, an interface mixin, an `@Inject` at the head of apoli's static `PowerHolderComponent.getPowerTypes(Entity, Class, boolean)`): for an entity without a component, Guava's new `ArrayList`; for apoli's own component with an empty table, a new fastutil `ObjectArrayList`: the very lists apoli returns. An injector that returns early although the method is hot, because its callers are dozens of handlers (ADR-019). 1.46 % to 0.62 %, the component's lookup.

**The pose test, and what the first patch of it showed.** The first patch injected at the head of `hasEntityPose` and read apoli's field through a method handle: 0.90 % to 0.53 %, all 0.53 % in the patch's own handler. Tick's own check of apoli's attribute powers showed the same: 2.5 % of the thread in its handler, unchanged by the faster listing under it. Both read apoli through method handles from handlers merged into the game's largest methods. Builds of the attribute handler, one profiled game each:

| Build | apoli's attribute handler, whole | Of which Tick's code |
|-|-|-|
| An `@Inject` at the head, two method handles a read (Tick 0.1.1 to now) | 2.5 to 2.7 % | 2.3 to 2.5 % |
| The same `@Inject`, the owner by a `@Shadow`, its table in fields (an experiment) | 1.8 % | 1.8 % |
| A `@Redirect` of the handler's listing, the table in fields, a shared empty list (an experiment) | 0.83 % | 0.13 % |
| The same with the table in a holder object read through a method reference | 1.67 % | 1.22 % |
| The same with the table kept per thread, no method reference on a read (final) | 0.79 % | 0.24 % |

So a method handle or an `invokedynamic` on each call is what cost, and after them the callback object and the boxed value of an injector that returns early: ADR-019. The final patches:

- **The attribute handler** (`ApoliModifyAttributeMixin`): a `@Redirect` of the handler's call to the listing. An owner whose table of powers is empty, or none of whose ModifyAttribute power types targets the attribute, gets `NoPowerTypes.LIST`, a shared empty list whose stream answers the handler's `filter`, `flatMap` and `toList` with itself and an empty list, nothing allocated; another gets apoli's own list. The table is that of the entity the thread is reading, kept while its reads follow each other (`OwnerMemo`, per thread, the owner and the table held weakly, in one immutable entry). What stays in the handler is apoli's own read of its weak reference to the owner, 0.5 %.
- **The pose test** (`ApoliEntityPoseMixin`): a `@Redirect` of the two calls in apoli's client handler at the end of `Entity.tick`, merged into `Entity`, to the comparison of the entity's field (a `@Shadow`) with the pose (`ApoliPose`, held against apoli's own expression in its test). 0.90 % to nothing. The handler is a client one: its patch is not applied on a dedicated server.

Measured, the final build (`2026-12-15-1617`, 8707 samples, the template of 16:05) against the two games before the step: the pose test 0.90 % to 0.00 %, the listing 1.46 % to 0.62 %, apoli's attribute handler about 2.5 % to 0.79 %: about 3.5 points of the server thread. The log has the six `patched apoli` lines and no warning. The games between are the builds of the table above (`-1515`, `-1529`, `-1539`, `-1608`); the pack's data changed twice during the day (the Quests session's templates), the scenes and the mods the same.

Review (an agent without the session's context), on the build of `-1608`: parity held on every path it read. Two real defects in the table kept on the attribute, both fixed by keeping it per thread and weakly: the game shares one instance of an attribute an entity never changed among all the entities of its type, so a table kept on the attribute pinned the last entity read, with its level and its server, after the world was left; and the server and client threads read those shared instances, so one thread's owner could be paired with another's table. Also fixed: a class named twice in what a patch rests on is refused; the listing that cannot be reached says so instead of failing on a null; tests hold a redirect's return type and that each member of the other mod a mixin shadows is named by a shape. Each new test was seen failing, on a stub or with a planted bug (four planted at once for the last ones).

Left as it is:

- A shape's token leaves out a field's type and the method an `invokedynamic` binds: `pose::equals` and the shadowed field's type are not held.
- The parameter test does not check a callback's position, nor that an injector is static where its target is.
- `ApoliPowerTable` and `ApoliPowers` reach apoli by name and have no unit test of that part; the game's `patched` lines and the measured shares stand in.
- If apoli's static listing could not be reached although its shape fits, the redirect cannot hand the call back: it fails with a message on the first owner that holds a power, rather than drop the power silently.

Seen in these profiles for later: apoli sets an attribute's owner again on every lookup, a new weak reference each time (`setAttributeInstanceOwner`, three handlers, 0.9 to 1.3 % of the thread), the pattern of step 4; the component's lookup through Cardinal Components (0.5 %); and Tick's entity type patch of step 4, 0.6 to 0.8 %, all in apoli's thread local.

## Step 8: the pack on a newer Java

Step 7 found that Java 21 walks a class's interfaces on a type test against one, and that a creature of the pack carries more than a hundred; Java 23 answers by a hashed lookup. The trial, on the user's word: the play bench on Java 25 (Temurin 25.0.3) against the launcher's Java 21.

Wildcrest's bench got two options for it (`0da94ed`, `c44ec50`, `15582bc`, `018e7d9` on its `main`, their tests seen failing first): `--java <java.exe>` runs the game on another Java, and `--add-config <file>` puts a config file in the bench's copy only.

The pack does not run on Java 25, nor on any Java from 22 on:

- Fabric Loader refuses it first: Cobblemon 1.8.4 asks for Java 21 exactly. The line can be lifted in the bench's copy (`fabric_loader_dependencies.json`, the pack's own with one more override).
- With the line lifted the game freezes while it loads: Cobblemon's battle engine runs on GraalVM 22.3, whose Truffle calls `sun.misc.Unsafe.ensureClassInitialized`, a method Java 22 removed (`NoSuchMethodError` in the thread `Cobblemon Showdown`, the log still for five minutes after it).

So Cobblemon's line is a real one, and the trial stops there: no measure on a newer Java while the pack has this Cobblemon. The two bench options stay, for the day it can be tried again. A first launch showed a trap of the bench itself: Fabric Loader's refusal opens a window and waits, so the game never ends by itself and the bench holds its lock until its timeout; the stuck game had to be stopped by hand.

## Step 9: three more levers, one kept

On the user's word, the next levers of step 6 and of step 7's profiles. Each was bound from the recorded samples first, then written, then measured in one profiled game (`2026-12-15-1735`, 7835 samples) against the game before (`2026-12-15-1617`).

| Lever | Before | After | Verdict |
|-|-|-|-|
| AdditionalEntityAttributes' hitbox sizes (in Medieval Origins): six attribute lookups per living entity per tick; the five instances kept on the entity | 1.31 % | 0.77 % | kept: 0.54 point |
| Eternal Starlight's armor pieces: a list of four made and walked per living entity per tick; an empty list for an entity that wears none | 1.84 % for its whole tick, 0.99 % read as the list | 1.93 % for its whole tick, 0.11 % as the list | not kept: the list's share went, the method's did not move |
| apoli's attribute owners: a new weak reference stored on each lookup; the one held kept for the same owner | 0.71 % | 0.61 % | not kept: under ADR-018's 0.3 % |

What the two that failed show: on these per-entity handlers the cost is the first read, in a tick, of an entity's own objects (its attribute map, its stacks, the weak reference an attribute holds), which the processor has to fetch; removing the instructions that happened to make that first read moves the fetch to the next instruction that needs the same object. Eternal Starlight's time moved from the list's iterator into the method itself; apoli's from the allocation of a reference into the read of the one held. A lever on such a handler pays only when it removes the read of an object nothing else in the tick reads: AdditionalEntityAttributes' six lookups in the attribute map went, and what stays under its sizes is apoli's read of its weak reference to the owner in each of the six values (0.54 %). The earlier patches removed work, not reads: allocations, method handles, an interface test, a callback per call.

The kept patch (`AeaKeptHitboxMixin`, four `@Redirect`s in the mod's two handlers in `LivingEntity`, through MixinSquared): the width and the height asked of this very entity are computed from five `AttributeInstance`s kept in fields on the entity (ADR-019), with the mod's own arithmetic (`ScaledSize`: each value held between a sixteenth and sixteen, one for an attribute the entity does not have, the product of the base and the three values, left to right, held between the same bounds), held against the mod's computation as its bytecode reads, to the last bit, in `ScaledSizeTest` (seen failing on a stub). An instance is kept once the entity has it, an absent one asked again; the mod's five attributes are read by name once (`AeaAttributes`), and its own two methods answer through a method handle for an entity that is not this one or when the attributes could not be read. It rests on an entity's instance of an attribute staying the same once made: the game's `AttributeMap` makes it in `getInstance` and never removes it (`assignAllValues`, `assignBaseValues` and `load` go through `getInstance`), and no mod of the pack removes or replaces one (the review read the three that touch the map: two only read, one unwraps a holder). A mod that rebuilt an entity's attribute map would leave the kept instances stale: no check holds that, it is what the patch rests on.

Not written, bound from the samples or read in the jar (step 6's agent): Thermoo's kept settings (0.60 %, a map lookup per effect per tick, the same first read), Mekanism's event post (0.39 %, most of it its radiation listener), Accessories (its holder read twice: skipping one changes the access record of a cache that expires), Goblin Traders (0.47 %, of which the regular expression 0.20 %).

Tried and removed with the two levers: a shape that is a run of instructions inside a long method (`Shape.within`, for Eternal Starlight's method of 1300 instructions), and the mixin tests' cases for a method a mod's mixin merges into a game class and for a redirected construction. They come back with the first patch that needs them.

Review of step 9 (an agent without the session's context, on the build with the three levers): no parity defect in any of them. For the patch kept, fixed after it, each with a test seen failing:

- Three of its four injectors were tied to nothing: the plugin and the mixin tests read only the one the patch is named by, so a wrong name in another would have dropped it without a word (`require = 0`). A `Patch` now lists its other injectors with the method each is made in (`alsoInjecting`); the plugin says when one did not land; the mixin tests hold the target, the parameters and the return type of every injector a mixin has, and refuse an injector its patch does not name (seen failing with one left out of the list, and with a planted `Entity` parameter in a second injector). Holding them all at once showed a class missing from the tests' table of names, which the three unchecked injectors had hidden.
- The mixin's own glue (which attribute, in which order, in which field) is out of a unit test's reach: with `HEATSINK_TICK_VERIFY=1` in the environment, each kept size is also asked of the mod and compared to the last bit. One play game with it (`2026-12-15-1757`, not a measure): `AdditionalEntityAttributes' hitbox sizes compared 4800000, different 0`, on the server and the render threads, the patch's line in the log and no injector reported missing.

Left as it is: `ShapesFitTargetModsTest` reads the first jar that holds a class, and the pack nests AdditionalEntityAttributes twice (1.8.0 in apoli and Mythic Metals, 2.0.0 in Medieval Origins, the one loaded); the two patched classes are the same in both today. The plugin is at 480 lines of 600: the next patch's shapes need its table of patches extracted first.

Closed on the user's word (2026-12-15): R-21.1 to R-21.4 are merged, about 6 points of Wildcrest's server thread, and step 9 found the levers left on the per-entity handlers to be reads that only move. What the profiles still show for another subject: apoli's weak reference to an attribute's owner (0.5 %), the component's lookup through Cardinal Components (0.5 %), Thermoo's effect predicates (1.2 %, not exact to skip), Cobblemon's own entity tick (2.3 % of its own code).
