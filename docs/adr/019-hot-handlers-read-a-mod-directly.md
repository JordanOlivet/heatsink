# ADR-019 — A hot patch reads the targeted mod directly, not through a method handle or an early return

**Date**: 2026-12-15 · **Status**: accepted · **Amends**: ADR-007 and ADR-008, on how a patch reads the targeted mod and on its injector

ADR-007 has a patch read another mod's value by name, through reflection kept in a method handle, so that the patch steps aside when the value cannot be read. ADR-008's first patches inject at the head of the other mod's handler and return early. Both are right where the patched code runs a few hundred times a tick. Measured at 1 ms in Wildcrest (R-21, `docs/journal/2026-12-14-r21-entity-handlers.md`), both cost more than they saved where it runs thousands of times:

- Tick's own check of apoli's attribute powers, an `@Inject` at the head of apoli's handler that read apoli through two method handles, was 2.5 % of the server thread, all of it in the injected handler itself, on 5450 attribute reads a tick. The handlers of other mods are merged into the game's largest methods (`Entity.tick`, an attribute's read), where the JIT no longer folds a method handle's call into the code around it; and an `@Inject` that returns early allocates its callback object and boxes the value it returns, on every call.
- The same handler answered through a `@Redirect` of the call it makes, the owner's table kept between reads, and a shared empty list: 0.79 % for apoli's whole handler, of which the patch's own code 0.24 %. One build of that redirect passed a method reference on each call (an `invokedynamic`): its own code was 1.22 %; without it, 0.13 % to 0.24 %. A pose test of apoli's read from the entity's field in its caller, instead of a method handle in the test: 0.53 % to nothing.

So, for a patch of code that runs thousands of times a tick or a frame:

- **Its hot path has no method handle and no lambda or method reference.** Both are calls the JIT folds away in a small method and leaves whole in a handler merged into a large one. A lambda made once, when a class loads, and called through its interface is fine.
- **It reads the targeted mod's members directly.** A field or method another mod's mixin merged into a game class is read by a `@Shadow` in a mixin on that class (`remap = false`), a value the patched code already computed by the injector's own parameters. A method handle stays for what runs once per entity and tick or less: resolving the table of the entity a thread is reading, a path taken for the few entities that do hold a power.
- **It steps aside by its shapes.** A `@Shadow` that is not there fails the mixin when the class loads, so it cannot step aside by itself. Every member a patch shadows is named by a shape the patch holds (ADR-007; the shapes of the mod's other classes since R-21), so a version of the mod without it leaves the patch out before the mixin applies. What stays is another mod removing the targeted mod's mixin from the class: the targeted mod is then broken on its own.
- **It prefers an injector that allocates nothing.** A `@Redirect` of a call inside the handler, which hands back a value the handler's own code then finishes on, over an `@Inject` that cancels: the callback object and the boxed return value are per call. An `@Inject` at the head stays right for a handler that runs a few hundred times a tick, where it is the simplest patch.
- **A value kept between calls retains nothing and belongs to one thread.** The game shares objects a patch would take for an entity's own (one instance of an attribute nobody changed, for all the entities of a type, read by the server and the client threads): a value kept on such an object pins the last entity read with its world, and pairs one thread's owner with another's value. What is kept is held weakly, per thread, in one immutable entry; its journal says what it rests on and what makes it change.
- **An `@Inject` that cancels stays where no single call can be redirected**: apoli's static listing of power types has dozens of callers, so its patch returns early at its head; its journal gives the measure.

Also from the same measure, a fact for the next patches: Java 21 answers a type test against an interface (`instanceof`, a cast) by walking the class's interfaces, and the pack's mixins add 48 interfaces to `Entity`, 37 to `LivingEntity`, 47 to `Player`, so a creature carries more than a hundred. A patch does not add an interface to those classes to read a value, and a mod's test against one of its interfaces on an entity is a cost a patch can remove.

Rejected:

- Keeping method handles everywhere, for the one way of stepping aside: 2.5 % of the server thread for a check meant to save time.
- A compile dependency on the targeted mod, or a stub of its classes, to call it directly: ADR-007 holds, a patch names the other mod's members as strings.
- An interface added to the game's class to reach the other mod's field (an accessor mixin): one more interface on classes whose type tests already walk a hundred.
