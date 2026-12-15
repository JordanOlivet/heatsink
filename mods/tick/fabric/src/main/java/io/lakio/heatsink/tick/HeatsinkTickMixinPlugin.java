package io.lakio.heatsink.tick;

import io.lakio.heatsink.core.Patch;
import io.lakio.heatsink.core.Shape;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.service.MixinService;

/**
 * Applies each patch of Heatsink: Tick only where it fits (ADR-007): the targeted mod loaded, and its
 * mixin handler, or its own method, still of the shape the patch was written against. A patch that does not fit is left out
 * with a warning, and the game runs as it would without it; one that applies says so in the log.
 */
public final class HeatsinkTickMixinPlugin implements IMixinConfigPlugin {

    private static final Logger LOG = LoggerFactory.getLogger("Heatsink: Tick");

    private static final String LIVING = "net/minecraft/class_1309";
    private static final String APOLI_MIXIN = "io/github/apace100/apoli/mixin/EntityAttributeInstanceMixin";
    private static final String LINKED_TYPE = "io/github/apace100/apoli/access/EntityLinkedType";
    private static final String ATTRIBUTE_POWER = "io/github/apace100/apoli/power/type/ModifyAttributePowerType";
    private static final String INVENTORY_UTIL = "io/github/apace100/apoli/util/InventoryUtil";
    private static final String POWER_HOLDER = "io/github/apace100/apoli/component/PowerHolderComponent";
    private static final String INVENTORY_POWER = "io/github/apace100/apoli/power/type/InventoryPowerType";
    private static final String INT_SET = "it/unimi/dsi/fastutil/ints/IntSet";
    private static final String BCLIB_MIXIN = "org/betterx/bclib/mixin/common/ChunkGeneratorMixin";
    // Read from BCLib 21.0.13 (Wildcrest, 2026-12-14): the rotation by the count, and the count's reset at the
    // start of each decoration, which the patch's own per-decoration count stands for.
    private static final Shape BCLIB_ROTATION = new Shape("bclib_updateFeatureSeed", "(J)J", List.of(
            "LLOAD 1", "ALOAD 0", "DUP", "GETFIELD " + BCLIB_MIXIN + ".bclib_featureIteratorSeed", "DUP_X1", "ICONST_1", "IADD",
            "PUTFIELD " + BCLIB_MIXIN + ".bclib_featureIteratorSeed", "INVOKESTATIC java/lang/Long.rotateRight(JI)J", "LRETURN"));
    private static final Shape BCLIB_RESET = new Shape("bclib_obBiomeGenerate",
            "(Lnet/minecraft/class_5281;Lnet/minecraft/class_2791;Lnet/minecraft/class_5138;Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V",
            List.of("ALOAD 0", "ICONST_0", "PUTFIELD " + BCLIB_MIXIN + ".bclib_featureIteratorSeed", "RETURN"));

    // apoli's other classes the patches rest on, read from apoli 2.12.0-pre.3 (2026-12-15).
    private static final String ENTITY_TYPE_MIXIN = "io/github/apace100/apoli/mixin/EntityTypeMixin";
    private static final String POSE_HOLDER = "io/github/apace100/apoli/access/ModifiedPoseHolder";
    private static final String ENTITY_MIXIN_CLIENT = "io/github/apace100/apoli/mixin/EntityMixinClient";
    private static final String POSE_TEST =
            "io/github/apace100/apoli/power/type/PosePowerType.hasEntityPose(Lnet/minecraft/class_1297;Lnet/minecraft/class_4050;)Z";
    private static final String POWER_HOLDER_IMPL = "io/github/apace100/apoli/component/PowerHolderComponentImpl";
    private static final Shape[] APOLI_LINKED_ENTITY = {
        new Shape("apoli$getEntity", "()Lnet/minecraft/class_1297;", List.of(
                "ALOAD 0", "GETFIELD " + ENTITY_TYPE_MIXIN + ".apoli$currentEntity", "INVOKEVIRTUAL java/lang/ThreadLocal.get()Ljava/lang/Object;",
                "CHECKCAST java/lang/ref/WeakReference", "ASTORE 1", "ALOAD 1", "IFNULL", "ALOAD 1",
                "INVOKEVIRTUAL java/lang/ref/WeakReference.get()Ljava/lang/Object;", "CHECKCAST net/minecraft/class_1297", "ARETURN",
                "ACONST_NULL", "ARETURN")),
        new Shape("apoli$setEntity", "(Lnet/minecraft/class_1297;)V", List.of(
                "ALOAD 0", "GETFIELD " + ENTITY_TYPE_MIXIN + ".apoli$currentEntity", "NEW java/lang/ref/WeakReference", "DUP", "ALOAD 1",
                "INVOKESPECIAL java/lang/ref/WeakReference.<init>(Ljava/lang/Object;)V",
                "INVOKEVIRTUAL java/lang/ThreadLocal.set(Ljava/lang/Object;)V", "RETURN"))};
    /** The component is read through getNullable, which getOptional wraps. */
    private static final Shape[] APOLI_COMPONENT_OF = {
        new Shape("getOptional", "(Lnet/minecraft/class_1297;)Ljava/util/Optional;", List.of(
                "ALOAD 0", "INVOKESTATIC " + POWER_HOLDER + ".getNullable(Lnet/minecraft/class_1297;)L" + POWER_HOLDER + ";",
                "INVOKESTATIC java/util/Optional.ofNullable(Ljava/lang/Object;)Ljava/util/Optional;", "ARETURN"))};
    /**
     * The static listing apoli's handlers ask an entity's power types through: the Optional of the component mapped
     * through the lambda, which asks the component; Guava's new list without a component. Then the lambda, and
     * getOptional, which wraps getNullable.
     */
    private static final Shape[] APOLI_LISTING = {
        new Shape("getPowerTypes", "(Lnet/minecraft/class_1297;Ljava/lang/Class;Z)Ljava/util/List;", List.of(
                "ALOAD 0", "INVOKESTATIC " + POWER_HOLDER + ".getOptional(Lnet/minecraft/class_1297;)Ljava/util/Optional;",
                "ALOAD 1", "ILOAD 2", "INVOKEDYNAMIC apply(Ljava/lang/Class;Z)Ljava/util/function/Function;",
                "INVOKEVIRTUAL java/util/Optional.map(Ljava/util/function/Function;)Ljava/util/Optional;",
                "INVOKESTATIC com/google/common/collect/Lists.newArrayList()Ljava/util/ArrayList;",
                "INVOKEVIRTUAL java/util/Optional.orElse(Ljava/lang/Object;)Ljava/lang/Object;",
                "CHECKCAST java/util/List", "ARETURN")),
        new Shape("lambda$getPowerTypes$6", "(Ljava/lang/Class;ZL" + POWER_HOLDER + ";)Ljava/util/List;", List.of(
                "ALOAD 2", "ALOAD 0", "ILOAD 1",
                "INVOKEINTERFACE " + POWER_HOLDER + ".getPowerTypes(Ljava/lang/Class;Z)Ljava/util/List;", "ARETURN")),
        APOLI_COMPONENT_OF[0]};
    /** The listing of the active power types of a class, which asks the one above. */
    private static final Shape APOLI_LISTING_OF_A_CLASS = new Shape("getPowerTypes",
            "(Lnet/minecraft/class_1297;Ljava/lang/Class;)Ljava/util/List;", List.of(
                    "ALOAD 0", "ALOAD 1", "ICONST_0",
                    "INVOKESTATIC " + POWER_HOLDER + ".getPowerTypes(Lnet/minecraft/class_1297;Ljava/lang/Class;Z)Ljava/util/List;", "ARETURN"));
    /** The component lists its power types by walking its table of powers alone, into a new fastutil list. */
    private static final Shape[] APOLI_LISTED_FROM_THE_TABLE = {
        new Shape("getPowerTypes", "(Ljava/lang/Class;)Ljava/util/List;", List.of(
                "ALOAD 0", "ALOAD 1", "ICONST_0",
                "INVOKEVIRTUAL " + POWER_HOLDER_IMPL + ".getPowerTypes(Ljava/lang/Class;Z)Ljava/util/List;", "ARETURN")),
        new Shape("getPowerTypes", "(Ljava/lang/Class;Z)Ljava/util/List;", List.of(
                "NEW it/unimi/dsi/fastutil/objects/ObjectArrayList", "DUP",
                "INVOKESPECIAL it/unimi/dsi/fastutil/objects/ObjectArrayList.<init>()V", "ASTORE 3",
                "ALOAD 0", "GETFIELD " + POWER_HOLDER_IMPL + ".powers", "INVOKEINTERFACE java/util/Map.values()Ljava/util/Collection;",
                "INVOKEINTERFACE java/util/Collection.iterator()Ljava/util/Iterator;", "ASTORE 4",
                "ALOAD 4", "INVOKEINTERFACE java/util/Iterator.hasNext()Z", "IFEQ",
                "ALOAD 4", "INVOKEINTERFACE java/util/Iterator.next()Ljava/lang/Object;",
                "CHECKCAST io/github/apace100/apoli/power/type/PowerType", "ASTORE 5",
                "ALOAD 1", "ALOAD 5", "INVOKEVIRTUAL java/lang/Class.isInstance(Ljava/lang/Object;)Z", "IFEQ",
                "ALOAD 1", "ALOAD 5", "INVOKEVIRTUAL java/lang/Class.cast(Ljava/lang/Object;)Ljava/lang/Object;",
                "CHECKCAST io/github/apace100/apoli/power/type/PowerType", "ASTORE 6",
                "ILOAD 2", "IFNE", "ALOAD 6", "INVOKEVIRTUAL io/github/apace100/apoli/power/type/PowerType.isActive()Z", "IFEQ",
                "ALOAD 3", "ALOAD 6", "INVOKEINTERFACE java/util/List.add(Ljava/lang/Object;)Z", "POP", "GOTO",
                "ALOAD 3", "ARETURN"))};

    // apoli's InventoryUtil, read from apoli 2.12.0-pre.3 (2026-12-15): forEachStack whole, the lambda that lists an
    // entity's inventory power types, and getAllSlots.
    private static final Shape APOLI_FOR_EACH_STACK = new Shape("forEachStack",
            "(Lnet/minecraft/class_1297;Ljava/util/function/Consumer;)V", List.of(
                    "ALOAD 0", "INVOKESTATIC " + INVENTORY_UTIL + ".getSelectedHotBarSlot(Lnet/minecraft/class_1297;)Ljava/util/OptionalInt;",
                    "ASTORE 2", "INVOKESTATIC " + INVENTORY_UTIL + ".getAllSlots()L" + INT_SET + ";",
                    "INVOKEINTERFACE " + INT_SET + ".iterator()Lit/unimi/dsi/fastutil/ints/IntIterator;",
                    "ASTORE 3", "ALOAD 3", "INVOKEINTERFACE java/util/Iterator.hasNext()Z", "IFEQ", "ALOAD 3",
                    "INVOKEINTERFACE java/util/Iterator.next()Ljava/lang/Object;", "CHECKCAST java/lang/Integer",
                    "INVOKEVIRTUAL java/lang/Integer.intValue()I", "ISTORE 4",
                    "ALOAD 2", "INVOKEVIRTUAL java/util/OptionalInt.isPresent()Z", "IFEQ",
                    "ALOAD 2", "INVOKEVIRTUAL java/util/OptionalInt.getAsInt()I", "ILOAD 4", "IF_ICMPNE", "GOTO",
                    "ALOAD 0", "ILOAD 4", "INVOKEVIRTUAL net/minecraft/class_1297.method_32318(I)Lnet/minecraft/class_5630;", "ASTORE 5",
                    "ALOAD 5", "INVOKEINTERFACE net/minecraft/class_5630.method_32327()Lnet/minecraft/class_1799;", "ASTORE 6",
                    "ALOAD 6", "INVOKEVIRTUAL net/minecraft/class_1799.method_7960()Z", "IFNE",
                    "ALOAD 1", "ALOAD 6", "INVOKEINTERFACE java/util/function/Consumer.accept(Ljava/lang/Object;)V", "GOTO",
                    "ALOAD 0", "INVOKESTATIC " + POWER_HOLDER + ".getOptional(Lnet/minecraft/class_1297;)Ljava/util/Optional;",
                    "INVOKEVIRTUAL java/util/Optional.stream()Ljava/util/stream/Stream;",
                    "INVOKEDYNAMIC apply()Ljava/util/function/Function;",
                    "INVOKEINTERFACE java/util/stream/Stream.map(Ljava/util/function/Function;)Ljava/util/stream/Stream;",
                    "INVOKEDYNAMIC apply()Ljava/util/function/Function;",
                    "INVOKEINTERFACE java/util/stream/Stream.flatMap(Ljava/util/function/Function;)Ljava/util/stream/Stream;",
                    "INVOKEINTERFACE java/util/stream/Stream.toList()Ljava/util/List;", "ASTORE 3",
                    "ALOAD 3", "INVOKEINTERFACE java/util/List.iterator()Ljava/util/Iterator;", "ASTORE 4",
                    "ALOAD 4", "INVOKEINTERFACE java/util/Iterator.hasNext()Z", "IFEQ>RETURN",
                    "ALOAD 4", "INVOKEINTERFACE java/util/Iterator.next()Ljava/lang/Object;", "CHECKCAST " + INVENTORY_POWER, "ASTORE 5",
                    "ICONST_0", "ISTORE 6", "ILOAD 6", "ALOAD 3", "INVOKEINTERFACE java/util/List.size()I", "IF_ICMPGE",
                    "ALOAD 5", "ILOAD 6", "INVOKEVIRTUAL " + INVENTORY_POWER + ".method_5438(I)Lnet/minecraft/class_1799;", "ASTORE 7",
                    "ALOAD 7", "INVOKEVIRTUAL net/minecraft/class_1799.method_7960()Z", "IFNE",
                    "ALOAD 1", "ALOAD 7", "INVOKEINTERFACE java/util/function/Consumer.accept(Ljava/lang/Object;)V",
                    "IINC", "GOTO", "GOTO", "RETURN"));
    private static final Shape APOLI_INVENTORY_POWERS = new Shape("lambda$forEachStack$11",
            "(L" + POWER_HOLDER + ";)Ljava/util/List;", List.of(
                    "ALOAD 0", "LDC L" + INVENTORY_POWER + ";",
                    "INVOKEINTERFACE " + POWER_HOLDER + ".getPowerTypes(Ljava/lang/Class;)Ljava/util/List;", "ARETURN"));
    private static final Shape APOLI_ALL_SLOTS = new Shape("getAllSlots", "()L" + INT_SET + ";", List.of(
                    "GETSTATIC " + INVENTORY_UTIL + ".ALL_SLOTS", "INVOKEINTERFACE " + INT_SET + ".isEmpty()Z", "IFEQ",
                    "INVOKESTATIC io/github/apace100/apoli/mixin/SlotRangesAccessor.getSlotRanges()Ljava/util/List;",
                    "INVOKEINTERFACE java/util/List.iterator()Ljava/util/Iterator;", "ASTORE 0", "ALOAD 0",
                    "INVOKEINTERFACE java/util/Iterator.hasNext()Z", "IFEQ", "ALOAD 0",
                    "INVOKEINTERFACE java/util/Iterator.next()Ljava/lang/Object;", "CHECKCAST net/minecraft/class_9348",
                    "ASTORE 1", "GETSTATIC " + INVENTORY_UTIL + ".ALL_SLOTS", "ALOAD 1",
                    "INVOKEINTERFACE net/minecraft/class_9348.method_58075()Lit/unimi/dsi/fastutil/ints/IntList;",
                    "INVOKEINTERFACE " + INT_SET + ".addAll(Lit/unimi/dsi/fastutil/ints/IntCollection;)Z", "POP", "GOTO",
                    "GETSTATIC " + INVENTORY_UTIL + ".ALL_SLOTS", "ARETURN"));

    // Read from Extra Spell Attributes 1.6.0 and apoli 2.12.0-pre.3 (inside Origins 1.13.0-pre.3), the
    // versions Wildcrest ships (2026-12-07), in the game's intermediary names, as in their jars. Each shape is
    // what the patch's reasoning rests on; ShapesFitTargetModsTest holds them against those jars.
    // Package-private for the tests, which tie each entry to its mixin and to the jars.
    static final Map<String, Patch> PATCHES = List.of(
            // The handler acts only when the attribute is above zero and the effect is there, both branches
            // leaving to its return otherwise, and reads nothing else first: without the effect it does nothing.
            new Patch("EsaHealthDissolutionMixin", "extraspellattributes", "com.extraspellattributes.mixin.LivingEntityMixin",
                    "getHealthDissolution",
                    List.of(new Shape("getHealthDissolution", "(Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;)V", List.of(
                            "ALOAD 0", "CHECKCAST " + LIVING, "ASTORE 2", "ALOAD 2",
                            "GETSTATIC com/extraspellattributes/ReabsorptionInit.DISSOLUTION",
                            "INVOKEVIRTUAL " + LIVING + ".method_45325(Lnet/minecraft/class_6880;)D",
                            "DCONST_0", "DCMPL", "IFLE>RETURN", "ALOAD 2",
                            "GETSTATIC com/extraspellattributes/ReabsorptionInit.DISSOLUTIONEFFECT",
                            "INVOKEVIRTUAL " + LIVING + ".method_6059(Lnet/minecraft/class_6880;)Z",
                            "IFEQ>RETURN"))),
                    "heatsink$onlyWithTheEffect",
                    "Extra Spell Attributes' dissolution check, on each read of a living entity's health, looks at the effect first"),
            // apoli's handler on Entity.getType: when the type is one of its linked types, it stores the entity
            // in the type and returns the type as it is. Read from apoli 2.12.0-pre.3 (Origins 1.13.0-pre.3,
            // Wildcrest, 2026-12-15). It rests on EntityTypeMixin: apoli$setEntity stores a weak reference to the
            // entity in a thread local, which apoli$getEntity reads back.
            new Patch("ApoliSameEntityMixin", "apoli", "io.github.apace100.apoli.mixin.EntityMixin", "apoli$modifyTypeTag",
                    List.of(new Shape("apoli$modifyTypeTag", "(Lnet/minecraft/class_1299;)Lnet/minecraft/class_1299;", List.of(
                            "ALOAD 1", "INSTANCEOF " + LINKED_TYPE, "IFEQ", "ALOAD 1", "CHECKCAST " + LINKED_TYPE, "ASTORE 2",
                            "ALOAD 2", "ALOAD 0", "CHECKCAST net/minecraft/class_1297",
                            "INVOKEINTERFACE " + LINKED_TYPE + ".apoli$setEntity(Lnet/minecraft/class_1297;)V",
                            "ALOAD 1", "ARETURN"))),
                    "heatsink$alreadyLinked",
                    "apoli's entity type links, on each Entity.getType, stored again only for another entity")
                    .alsoRestingOn("io.github.apace100.apoli.mixin.EntityTypeMixin", APOLI_LINKED_ENTITY),
            // apoli's client handler at the end of Entity.tick, merged into Entity, read whole: it asks its pose test
            // twice of this very entity (the local it loads is this, cast), with two poses that are constants, and
            // counts ticks on the answers. It rests on the test (for an entity that is one of apoli's
            // ModifiedPoseHolders, as every entity is: the Optional of its modified pose mapped through pose::equals,
            // false when empty) and on EntityMixin's getter, the Optional of the field apoli$modifiedEntityPose. That
            // no class overrides the getter was read in the jar. Read from apoli 2.12.0-pre.3 (2026-12-15).
            new Patch("ApoliEntityPoseMixin", "apoli", "io.github.apace100.apoli.mixin.EntityMixinClient", "apoli$tickPseudoVars",
                    List.of(new Shape("apoli$tickPseudoVars", "(Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V", List.of(
                            "ALOAD 0", "CHECKCAST net/minecraft/class_1297", "ASTORE 2",
                            "ALOAD 2", "GETSTATIC net/minecraft/class_4050.field_18082", "INVOKESTATIC " + POSE_TEST, "IFEQ",
                            "ALOAD 0", "DUP", "GETFIELD " + ENTITY_MIXIN_CLIENT + ".apoli$pseudoDeathTicks", "ICONST_1", "IADD",
                            "PUTFIELD " + ENTITY_MIXIN_CLIENT + ".apoli$pseudoDeathTicks", "GOTO",
                            "ALOAD 0", "ICONST_0", "PUTFIELD " + ENTITY_MIXIN_CLIENT + ".apoli$pseudoDeathTicks",
                            "ALOAD 2", "GETSTATIC net/minecraft/class_4050.field_18077", "INVOKESTATIC " + POSE_TEST, "IFEQ",
                            "ALOAD 0", "DUP", "GETFIELD " + ENTITY_MIXIN_CLIENT + ".apoli$pseudoFallFlyingTicks", "ICONST_1", "IADD",
                            "PUTFIELD " + ENTITY_MIXIN_CLIENT + ".apoli$pseudoFallFlyingTicks", "GOTO>RETURN",
                            "ALOAD 0", "ICONST_0", "PUTFIELD " + ENTITY_MIXIN_CLIENT + ".apoli$pseudoFallFlyingTicks", "RETURN"))),
                    "heatsink$poseOfThisEntity",
                    "apoli's pose test, twice at the end of each entity's tick, read from the entity's field")
                    .alsoRestingOn("io.github.apace100.apoli.power.type.PosePowerType",
                            new Shape("hasEntityPose", "(Lnet/minecraft/class_1297;Lnet/minecraft/class_4050;)Z", List.of(
                                    "ALOAD 0", "INSTANCEOF " + POSE_HOLDER, "IFEQ", "ALOAD 0", "CHECKCAST " + POSE_HOLDER, "ASTORE 2",
                                    "ALOAD 2", "INVOKEINTERFACE " + POSE_HOLDER + ".apoli$getModifiedEntityPose()Ljava/util/Optional;",
                                    "ALOAD 1", "DUP", "INVOKESTATIC java/util/Objects.requireNonNull(Ljava/lang/Object;)Ljava/lang/Object;", "POP",
                                    "INVOKEDYNAMIC apply(Lnet/minecraft/class_4050;)Ljava/util/function/Function;",
                                    "INVOKEVIRTUAL java/util/Optional.map(Ljava/util/function/Function;)Ljava/util/Optional;",
                                    "ICONST_0", "INVOKESTATIC java/lang/Boolean.valueOf(Z)Ljava/lang/Boolean;",
                                    "INVOKEVIRTUAL java/util/Optional.orElse(Ljava/lang/Object;)Ljava/lang/Object;", "CHECKCAST java/lang/Boolean",
                                    "INVOKEVIRTUAL java/lang/Boolean.booleanValue()Z", "IFEQ", "ICONST_1", "GOTO>IRETURN", "ICONST_0", "IRETURN")))
                    .alsoRestingOn("io.github.apace100.apoli.mixin.EntityMixin",
                            new Shape("apoli$getModifiedEntityPose", "()Ljava/util/Optional;", List.of(
                                    "ALOAD 0", "GETFIELD io/github/apace100/apoli/mixin/EntityMixin.apoli$modifiedEntityPose",
                                    "INVOKESTATIC java/util/Optional.ofNullable(Ljava/lang/Object;)Ljava/util/Optional;", "ARETURN"))),
            // apoli's own static method (ADR-010), read whole, the one its handlers list an entity's power types
            // through: the Optional of the component mapped through the lambda, which asks the component; Guava's new
            // list without a component. It rests on getOptional wrapping getNullable, and on the component listing its
            // power types by walking its table of powers alone, into a new fastutil list.
            new Patch("ApoliNoPowerTypesMixin", "apoli", "io.github.apace100.apoli.component.PowerHolderComponent", "getPowerTypes",
                    List.of(APOLI_LISTING),
                    "heatsink$noPowerTypes",
                    "apoli's power types of an entity, asked by its handlers, answered at once for an entity that holds no power")
                    .alsoRestingOn("io.github.apace100.apoli.component.PowerHolderComponentImpl", APOLI_LISTED_FROM_THE_TABLE),
            // The handler lists the owner's ModifyAttribute power types, keeps those whose attribute is this one
            // (the lambda, by reference) and returns the value as it is when they give no modifier.
            // It rests on the listing: the Optional of the owner's component, asked through the lambda, which walks
            // the component's table of powers; an empty table, or no component, gives an empty list.
            new Patch("ApoliModifyAttributeMixin", "apoli", "io.github.apace100.apoli.mixin.EntityAttributeInstanceMixin",
                    "apoli$modifyAttribute",
                    List.of(new Shape("apoli$modifyAttribute", "(D)D", List.of(
                                    "ALOAD 0", "INVOKEVIRTUAL " + APOLI_MIXIN + ".apoli$getOwner()Lnet/minecraft/class_1297;",
                                    "LDC L" + ATTRIBUTE_POWER + ";",
                                    "INVOKESTATIC io/github/apace100/apoli/component/PowerHolderComponent.getPowerTypes(Lnet/minecraft/class_1297;Ljava/lang/Class;)Ljava/util/List;",
                                    "INVOKEINTERFACE java/util/List.stream()Ljava/util/stream/Stream;",
                                    "ALOAD 0", "INVOKEDYNAMIC test(L" + APOLI_MIXIN + ";)Ljava/util/function/Predicate;",
                                    "INVOKEINTERFACE java/util/stream/Stream.filter(Ljava/util/function/Predicate;)Ljava/util/stream/Stream;",
                                    "INVOKEDYNAMIC apply()Ljava/util/function/Function;",
                                    "INVOKEINTERFACE java/util/stream/Stream.flatMap(Ljava/util/function/Function;)Ljava/util/stream/Stream;",
                                    "INVOKEINTERFACE java/util/stream/Stream.toList()Ljava/util/List;",
                                    "ASTORE 3", "ALOAD 3", "INVOKEINTERFACE java/util/List.isEmpty()Z", "IFEQ", "DLOAD 1", "DRETURN")),
                            new Shape("lambda$apoli$modifyAttribute$0", "(L" + ATTRIBUTE_POWER + ";)Z", List.of(
                                    "ALOAD 1", "INVOKEVIRTUAL " + ATTRIBUTE_POWER + ".getAttribute()Lnet/minecraft/class_6880;",
                                    "ALOAD 0", "INVOKEVIRTUAL " + APOLI_MIXIN + ".method_6198()Lnet/minecraft/class_6880;",
                                    "IF_ACMPNE"))),
                    "heatsink$noPowerForThisAttribute",
                    "apoli's attribute powers, on each read of an attribute, skipped when none targets the attribute")
                    .alsoRestingOn("io.github.apace100.apoli.component.PowerHolderComponent", APOLI_LISTING_OF_A_CLASS, APOLI_LISTING[0],
                            APOLI_LISTING[1], APOLI_LISTING[2])
                    .alsoRestingOn("io.github.apace100.apoli.component.PowerHolderComponentImpl", APOLI_LISTED_FROM_THE_TABLE),
            // apoli's own method, not a handler (ADR-010), read whole: it walks the set of every slot number through
            // Iterator.next, asks the entity's slot for each and gives its stack to the action unless it is empty;
            // then it lists the entity's inventory power types and walks theirs. getAllSlots fills the set only
            // when it is empty; that no other method writes the set was read in the jar, not checked here.
            new Patch("ApoliInventorySlotsMixin", "apoli", "io.github.apace100.apoli.util.InventoryUtil",
                    "forEachStack", List.of(APOLI_FOR_EACH_STACK, APOLI_ALL_SLOTS),
                    "heatsink$frozenSlots",
                    "apoli's item stack links, on each living entity's tick, walk the slot numbers without boxing them,"
                            + " and only the equipment's for an entity that keeps the game's slots"),
            // The same method's end: the list of inventory power types comes from the lambda, the component's
            // active power types of that class, and an empty list leaves nothing to do before the return.
            // It rests on the component listing its power types by walking its table of powers alone, and on
            // getOptional wrapping getNullable.
            new Patch("ApoliNoInventoryPowersMixin", "apoli", "io.github.apace100.apoli.util.InventoryUtil",
                    "forEachStack", List.of(APOLI_FOR_EACH_STACK, APOLI_INVENTORY_POWERS),
                    "heatsink$noInventoryPower",
                    "apoli's item stack links, on each living entity's tick, list no inventory power for an entity that holds no power")
                    .alsoRestingOn("io.github.apace100.apoli.component.PowerHolderComponent", APOLI_COMPONENT_OF)
                    .alsoRestingOn("io.github.apace100.apoli.component.PowerHolderComponentImpl", APOLI_LISTED_FROM_THE_TABLE),
            // Puffish's own method (ADR-010): a positional random, three draws in [-2, 2] moving the block,
            // then the game's getBiome at the moved block, returned as it is. The answer is therefore one of
            // the quarts around the block, which the patch reads (Heatsink R-17). Read from Puffish's Biome
            // Dither 1.0.0 (Wildcrest, 2026-12-14).
            new Patch("DitherKnownBiomeMixin", "puffish_biome_dither", "net.puffish.biomedithermod.DitheringBiomeAccess",
                    "method_22393",
                    List.of(new Shape("method_22393", "(Lnet/minecraft/class_2338;)Lnet/minecraft/class_6880;", List.of(
                            "ALOAD 0", "GETFIELD net/puffish/biomedithermod/DitheringBiomeAccess.splitter", "ALOAD 1",
                            "INVOKEINTERFACE net/minecraft/class_6574.method_38419(Lnet/minecraft/class_2338;)Lnet/minecraft/class_5819;",
                            "ASTORE 2", "ALOAD 0", "ALOAD 1",
                            "ALOAD 2", "ICONST_5", "INVOKEINTERFACE net/minecraft/class_5819.method_43048(I)I", "ICONST_2", "ISUB",
                            "ALOAD 2", "ICONST_5", "INVOKEINTERFACE net/minecraft/class_5819.method_43048(I)I", "ICONST_2", "ISUB",
                            "ALOAD 2", "ICONST_5", "INVOKEINTERFACE net/minecraft/class_5819.method_43048(I)I", "ICONST_2", "ISUB",
                            "INVOKEVIRTUAL net/minecraft/class_2338.method_10069(III)Lnet/minecraft/class_2338;",
                            "INVOKESPECIAL net/minecraft/class_4543.method_22393(Lnet/minecraft/class_2338;)Lnet/minecraft/class_6880;",
                            "ARETURN"))),
                    "heatsink$knownBiome",
                    "Biome Dither's lookups, on each block of the surface, given at once where every quart they can pick from holds one biome"),
            // AdditionalEntityAttributes' two handlers in LivingEntity, read whole: each asks the mod's width and
            // height of this very entity with a base of one. They rest on the two computations and on the value
            // they read three times, each an attribute's lookup. Read from AdditionalEntityAttributes 2.0.0 (in
            // Medieval Origins, Wildcrest, 2026-12-15).
            new Patch("AeaKeptHitboxMixin", "additionalentityattributes",
                    "de.dafuqs.additionalentityattributes.mixin.common.LivingEntityScaleMixin", "additionalEntityAttributes$recalculateDimensions",
                    List.of(new Shape("additionalEntityAttributes$recalculateDimensions",
                                    "(Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V", List.of(
                            "ALOAD 0", "CHECKCAST net/minecraft/class_1309", "ASTORE 2", "ICONST_0", "ISTORE 3", "ALOAD 2", "DCONST_1",
                            "INVOKESTATIC de/dafuqs/additionalentityattributes/Support.getHitboxWidth(Lnet/minecraft/class_1309;D)D", "DSTORE 4",
                            "ALOAD 2", "DCONST_1",
                            "INVOKESTATIC de/dafuqs/additionalentityattributes/Support.getHitboxHeight(Lnet/minecraft/class_1309;D)D", "DSTORE 6",
                            "ALOAD 0",
                            "GETFIELD de/dafuqs/additionalentityattributes/mixin/common/LivingEntityScaleMixin.additionalEntityAttributes$hasInitializedDimensions",
                            "IFNE", "ALOAD 0", "DLOAD 4",
                            "PUTFIELD de/dafuqs/additionalentityattributes/mixin/common/LivingEntityScaleMixin.additionalEntityAttributes$previousHitboxWidth",
                            "ALOAD 0", "DLOAD 6",
                            "PUTFIELD de/dafuqs/additionalentityattributes/mixin/common/LivingEntityScaleMixin.additionalEntityAttributes$previousHitboxHeight",
                            "ALOAD 0", "ICONST_1",
                            "PUTFIELD de/dafuqs/additionalentityattributes/mixin/common/LivingEntityScaleMixin.additionalEntityAttributes$hasInitializedDimensions",
                            "ALOAD 2", "INVOKEVIRTUAL net/minecraft/class_1309.method_18382()V", "RETURN", "DLOAD 4", "ALOAD 0",
                            "GETFIELD de/dafuqs/additionalentityattributes/mixin/common/LivingEntityScaleMixin.additionalEntityAttributes$previousHitboxWidth",
                            "DCMPL", "IFEQ", "ALOAD 0", "DLOAD 4",
                            "PUTFIELD de/dafuqs/additionalentityattributes/mixin/common/LivingEntityScaleMixin.additionalEntityAttributes$previousHitboxWidth",
                            "ICONST_1", "ISTORE 3", "DLOAD 6", "ALOAD 0",
                            "GETFIELD de/dafuqs/additionalentityattributes/mixin/common/LivingEntityScaleMixin.additionalEntityAttributes$previousHitboxHeight",
                            "DCMPL", "IFEQ", "ALOAD 0", "DLOAD 6",
                            "PUTFIELD de/dafuqs/additionalentityattributes/mixin/common/LivingEntityScaleMixin.additionalEntityAttributes$previousHitboxHeight",
                            "ICONST_1", "ISTORE 3", "ILOAD 3", "IFEQ>RETURN", "ALOAD 2", "INVOKEVIRTUAL net/minecraft/class_1309.method_18382()V",
                            "RETURN")),
                            new Shape("additionalEntityAttributes$modifyDimensions", "(Lnet/minecraft/class_4048;)Lnet/minecraft/class_4048;", List.of(
                            "ALOAD 1", "ALOAD 0", "CHECKCAST net/minecraft/class_1309", "DCONST_1",
                            "INVOKESTATIC de/dafuqs/additionalentityattributes/Support.getHitboxWidth(Lnet/minecraft/class_1309;D)D", "D2F",
                            "ALOAD 0", "CHECKCAST net/minecraft/class_1309", "DCONST_1",
                            "INVOKESTATIC de/dafuqs/additionalentityattributes/Support.getHitboxHeight(Lnet/minecraft/class_1309;D)D", "D2F",
                            "INVOKEVIRTUAL net/minecraft/class_4048.method_19539(FF)Lnet/minecraft/class_4048;", "ARETURN"))),
                    "heatsink$keptHitboxWidthInTick",
                    "AdditionalEntityAttributes' hitbox sizes, on each living entity's tick, computed from attribute instances kept on the entity")
                    .alsoInjecting("additionalEntityAttributes$recalculateDimensions", "heatsink$keptHitboxHeightInTick")
                    .alsoInjecting("additionalEntityAttributes$modifyDimensions", "heatsink$keptHitboxWidthInDimensions",
                            "heatsink$keptHitboxHeightInDimensions")
                    .alsoRestingOn("de.dafuqs.additionalentityattributes.Support",
                            new Shape("getHitboxWidth", "(Lnet/minecraft/class_1309;D)D", List.of(
                            "DLOAD 1", "ALOAD 0", "GETSTATIC de/dafuqs/additionalentityattributes/AdditionalEntityAttributes.WIDTH",
                            "INVOKESTATIC de/dafuqs/additionalentityattributes/Support.getScaleAttributeModifierValue(Lnet/minecraft/class_1309;Lnet/minecraft/class_6880;)D",
                            "DMUL", "ALOAD 0", "GETSTATIC de/dafuqs/additionalentityattributes/AdditionalEntityAttributes.HITBOX_SCALE",
                            "INVOKESTATIC de/dafuqs/additionalentityattributes/Support.getScaleAttributeModifierValue(Lnet/minecraft/class_1309;Lnet/minecraft/class_6880;)D",
                            "DMUL", "ALOAD 0", "GETSTATIC de/dafuqs/additionalentityattributes/AdditionalEntityAttributes.HITBOX_WIDTH",
                            "INVOKESTATIC de/dafuqs/additionalentityattributes/Support.getScaleAttributeModifierValue(Lnet/minecraft/class_1309;Lnet/minecraft/class_6880;)D",
                            "DMUL", "LDC 0.0625", "LDC 16.0", "INVOKESTATIC net/minecraft/class_3532.method_15350(DDD)D", "DRETURN")),
                            new Shape("getHitboxHeight", "(Lnet/minecraft/class_1309;D)D", List.of(
                            "DLOAD 1", "ALOAD 0", "GETSTATIC de/dafuqs/additionalentityattributes/AdditionalEntityAttributes.HEIGHT",
                            "INVOKESTATIC de/dafuqs/additionalentityattributes/Support.getScaleAttributeModifierValue(Lnet/minecraft/class_1309;Lnet/minecraft/class_6880;)D",
                            "DMUL", "ALOAD 0", "GETSTATIC de/dafuqs/additionalentityattributes/AdditionalEntityAttributes.HITBOX_SCALE",
                            "INVOKESTATIC de/dafuqs/additionalentityattributes/Support.getScaleAttributeModifierValue(Lnet/minecraft/class_1309;Lnet/minecraft/class_6880;)D",
                            "DMUL", "ALOAD 0", "GETSTATIC de/dafuqs/additionalentityattributes/AdditionalEntityAttributes.HITBOX_HEIGHT",
                            "INVOKESTATIC de/dafuqs/additionalentityattributes/Support.getScaleAttributeModifierValue(Lnet/minecraft/class_1309;Lnet/minecraft/class_6880;)D",
                            "DMUL", "LDC 0.0625", "LDC 16.0", "INVOKESTATIC net/minecraft/class_3532.method_15350(DDD)D", "DRETURN")),
                            new Shape("getScaleAttributeModifierValue", "(Lnet/minecraft/class_1309;Lnet/minecraft/class_6880;)D", List.of(
                            "DCONST_1", "DSTORE 2", "ALOAD 0", "IFNONNULL", "DLOAD 2", "DRETURN", "ALOAD 0", "ALOAD 1",
                            "INVOKEVIRTUAL net/minecraft/class_1309.method_5996(Lnet/minecraft/class_6880;)Lnet/minecraft/class_1324;", "ASTORE 4",
                            "ALOAD 4", "IFNULL", "ALOAD 4", "INVOKEVIRTUAL net/minecraft/class_1324.method_6194()D", "DSTORE 2", "DLOAD 2",
                            "LDC 0.0625", "LDC 16.0", "INVOKESTATIC net/minecraft/class_3532.method_15350(DDD)D", "DRETURN"))),
            // The handler returns the seed rotated by the count, then counts one more; the reset sets it to zero.
            new Patch("BclibFeatureSeedMixin", "bclib", "org.betterx.bclib.mixin.common.ChunkGeneratorMixin",
                    "bclib_updateFeatureSeed", List.of(BCLIB_ROTATION, BCLIB_RESET), "heatsink$perThreadFeatureSeed",
                    "BCLib's feature seeds, in each chunk's decoration, counted per decoration and decorating thread")
    ).stream().collect(Collectors.toMap(Patch::mixin, Function.identity()));

    /** The patches of a handler the targeted mod merges on the client only: nothing to patch on a dedicated server. */
    private static final Set<String> CLIENT_HANDLERS = Set.of("ApoliEntityPoseMixin");

    private String mixinPackage = "";

    @Override
    public void onLoad(String mixinPackage) {
        this.mixinPackage = mixinPackage + ".";
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        Patch patch = PATCHES.get(mixinClassName.substring(mixinPackage.length()));
        if (patch == null) {
            LOG.warn("no patch declared for the mixin {}: left out", mixinClassName);
            return false;
        }
        if (!FabricLoader.getInstance().isModLoaded(patch.modId())) {
            LOG.info("{} is not loaded: no patch of {}.{}", patch.modId(), patch.foreignMixin(), patch.handler());
            return false;
        }
        if (CLIENT_HANDLERS.contains(patch.mixin()) && FabricLoader.getInstance().getEnvironmentType() != EnvType.CLIENT) {
            LOG.info("{}.{} is a client handler, not merged on a dedicated server: no patch of it", patch.foreignMixin(), patch.handler());
            return false;
        }
        ClassNode handlerClass;
        try {
            handlerClass = MixinService.getService().getBytecodeProvider().getClassNode(patch.foreignMixin());
        } catch (ClassNotFoundException | IOException error) {
            LOG.warn("cannot read {} of {}: its patch is left out", patch.foreignMixin(), patch.modId(), error);
            return false;
        }
        if (!patch.fits(handlerClass)) {
            LOG.warn("{} {}: {}.{} no longer has the shape the patch was written against: the patch is left out",
                    patch.modId(), version(patch.modId()), patch.foreignMixin(), patch.handler());
            return false;
        }
        for (String other : patch.elsewhere().keySet()) {
            ClassNode otherClass;
            try {
                otherClass = MixinService.getService().getBytecodeProvider().getClassNode(other);
            } catch (ClassNotFoundException | IOException error) {
                LOG.warn("cannot read {} of {}, which the patch of {}.{} rests on: the patch is left out",
                        other, patch.modId(), patch.foreignMixin(), patch.handler(), error);
                return false;
            }
            if (!patch.fitsElsewhere(other, otherClass)) {
                LOG.warn("{} {}: {} no longer has the methods the patch of {}.{} rests on: the patch is left out",
                        patch.modId(), version(patch.modId()), other, patch.foreignMixin(), patch.handler());
                return false;
            }
        }
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        Patch patch = PATCHES.get(mixinClassName.substring(mixinPackage.length()));
        // The injector is not required (require = 0): when the other mod's handler was not merged (another mod
        // cancelled its mixin), or its method no longer has the call, nothing calls it, and the game starts as
        // it would without the patch.
        if (handlerCallsInjector(targetClass, patch)) {
            LOG.info("patched {} {}: {}", patch.modId(), version(patch.modId()), patch.what());
            for (Patch.Landing other : patch.others()) {
                if (!lands(targetClass, patch, other)) {
                    LOG.warn("{} {}: the patch's injector {} did not land in {} of {}: that part runs the mod's own code",
                            patch.modId(), version(patch.modId()), other.injector(), other.handler(), targetClassName);
                }
            }
        } else {
            LOG.warn("{} {}: the patch's injector did not land in {} of {} (the method missing, or another mod changed it): the patch did not apply",
                    patch.modId(), version(patch.modId()), patch.handler(), targetClassName);
        }
    }

    /** Whether the patched method calls the patch's injector: the mod's own method, or its merged handler,
     * whose name ends with $ and the handler's, as Mixin merges it (for instance
     * handler$hga000$extraspellattributes$getHealthDissolution, modifyReturnValue$bgi000$apoli$modifyAttribute),
     * or with $, the mod's id, $ and the handler's name without its own "id_" prefix, which Mixin drops
     * (BCLib's bclib_updateFeatureSeed merges as modify$cfd000$bclib$updateFeatureSeed). */
    static boolean handlerCallsInjector(ClassNode targetClass, Patch patch) {
        return calls(targetClass, patch.modId(), patch.handler(), patch.handlerDescriptor(), patch.injector());
    }

    private static boolean calls(ClassNode targetClass, String modId, String handler, String descriptor, String injector) {
        String mergedSuffix = "$" + handler;
        String idPrefix = modId + "_";
        String strippedSuffix = handler.startsWith(idPrefix) ? "$" + modId + "$" + handler.substring(idPrefix.length()) : mergedSuffix;
        for (MethodNode method : targetClass.methods) {
            boolean patched = method.name.equals(handler) || method.name.endsWith(mergedSuffix) || method.name.endsWith(strippedSuffix);
            if (patched && method.desc.equals(descriptor)) {
                for (AbstractInsnNode instruction : method.instructions) {
                    if (instruction instanceof MethodInsnNode call && call.name.contains(injector)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** Whether one of the patch's injectors is called by the method it is made in. */
    static boolean lands(ClassNode targetClass, Patch patch, Patch.Landing landing) {
        return calls(targetClass, patch.modId(), landing.handler(), patch.shapeOf(landing.handler()).descriptor(), landing.injector());
    }

    private static String version(String modId) {
        return FabricLoader.getInstance().getModContainer(modId)
                .map(mod -> mod.getMetadata().getVersion().getFriendlyString())
                .orElse("(not loaded)");
    }
}
