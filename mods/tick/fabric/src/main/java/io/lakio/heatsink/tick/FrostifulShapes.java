package io.lakio.heatsink.tick;

import io.lakio.heatsink.core.Shape;
import java.util.List;

/**
 * Frostiful's skating, read whole where the patch rests on it, from Frostiful 2.3.1 (Wildcrest, 2026-12-16): the
 * handler at the end of {@code LivingEntity.aiStep} reads the block under the entity, sets skating to ice and pose and
 * skates, gives the block to the walking penalty, which is set only on the ground with skates, and to the stop
 * effects, only while skating; skating is a bit of a component that keeps what it is given, and the pose test reads.
 */
final class FrostifulShapes {

    private static final String FROSTIFUL = "com/github/thedeathlycow/frostiful/mixins/entity/ice_skating/LivingEntityMovementMixin";
    private static final String SKATER = "com/github/thedeathlycow/frostiful/entity/IceSkater";
    private static final String SKATE_COMPONENT = "com/github/thedeathlycow/frostiful/entity/component/LivingEntityComponents";

    static final Shape HANDLER = new Shape("updateIsIceSkating", "(Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V", List.of(
                "ALOAD 0", "INVOKEVIRTUAL " + FROSTIFUL + ".method_37908()Lnet/minecraft/class_1937;", "ASTORE 2", "ALOAD 2",
                "INVOKEVIRTUAL net/minecraft/class_1937.method_16107()Lnet/minecraft/class_3695;", "ASTORE 3", "ALOAD 3",
                "LDC frostiful.ice_skate_tick", "INVOKEINTERFACE net/minecraft/class_3695.method_15396(Ljava/lang/String;)V",
                "ALOAD 2", "ALOAD 0", "INVOKEVIRTUAL " + FROSTIFUL + ".method_23314()Lnet/minecraft/class_2338;",
                "INVOKEVIRTUAL net/minecraft/class_1937.method_8320(Lnet/minecraft/class_2338;)Lnet/minecraft/class_2680;",
                "ASTORE 4", "ALOAD 0", "ALOAD 4", "GETSTATIC net/minecraft/class_3481.field_15467",
                "INVOKEVIRTUAL net/minecraft/class_2680.method_26164(Lnet/minecraft/class_6862;)Z", "IFEQ", "ALOAD 0",
                "INVOKESTATIC " + SKATER + ".frostiful$isInSkatingPose(Lnet/minecraft/class_1297;)Z", "IFEQ", "ALOAD 0",
                "INVOKEVIRTUAL " + FROSTIFUL + ".frostiful$isWearingSkates()Z", "IFEQ", "ICONST_1", "GOTO", "ICONST_0",
                "INVOKEVIRTUAL " + FROSTIFUL + ".frostiful$setSkating(Z)V", "ALOAD 0", "ALOAD 4",
                "INVOKEVIRTUAL " + FROSTIFUL + ".updateSlowness(Lnet/minecraft/class_2680;)V", "ALOAD 0",
                "INVOKEVIRTUAL " + FROSTIFUL + ".frostiful$isIceSkating()Z", "IFEQ", "ALOAD 0",
                "INVOKESTATIC " + SKATER + ".frostiful$isMoving(Lnet/minecraft/class_1297;)Z", "IFEQ", "ALOAD 0",
                "INVOKEVIRTUAL " + FROSTIFUL + ".method_5839()V", "ALOAD 0", "INVOKEVIRTUAL " + FROSTIFUL + ".method_5715()Z",
                "IFEQ", "ALOAD 0", "ALOAD 4", "INVOKEVIRTUAL " + FROSTIFUL + ".applyStopEffects(Lnet/minecraft/class_2680;)V",
                "ALOAD 3", "INVOKEINTERFACE net/minecraft/class_3695.method_15407()V", "RETURN"
    ));
    static final Shape WALKING_PENALTY = new Shape("updateSlowness", "(Lnet/minecraft/class_2680;)V", List.of(
                "ALOAD 0", "INVOKEVIRTUAL " + FROSTIFUL + ".method_24828()Z", "IFEQ", "ALOAD 0",
                "INVOKEVIRTUAL " + FROSTIFUL + ".frostiful$isWearingSkates()Z", "IFEQ", "ALOAD 1",
                "GETSTATIC net/minecraft/class_3481.field_15467",
                "INVOKEVIRTUAL net/minecraft/class_2680.method_26164(Lnet/minecraft/class_6862;)Z", "IFNE", "ICONST_1", "GOTO",
                "ICONST_0", "ISTORE 2", "ILOAD 2", "ALOAD 0", "GETFIELD " + FROSTIFUL + ".frostiful$wasSlowed", "IF_ICMPEQ",
                "ALOAD 0", "CHECKCAST net/minecraft/class_1309", "ILOAD 2",
                "INVOKESTATIC " + SKATER + ".frostiful$updateSkateWalkPenalityModifier(Lnet/minecraft/class_1309;Z)V",
                "ALOAD 0", "ILOAD 2", "PUTFIELD " + FROSTIFUL + ".frostiful$wasSlowed", "RETURN"
    ));
    static final Shape SKATES = new Shape("frostiful$isWearingSkates", "()Z", List.of(
                "ALOAD 0", "GETSTATIC net/minecraft/class_1304.field_6166",
                "INVOKEVIRTUAL " + FROSTIFUL + ".method_6118(Lnet/minecraft/class_1304;)Lnet/minecraft/class_1799;",
                "GETSTATIC com/github/thedeathlycow/frostiful/registry/tag/FItemTags.ICE_SKATES",
                "INVOKEVIRTUAL net/minecraft/class_1799.method_31573(Lnet/minecraft/class_6862;)Z", "IRETURN"
    ));
    static final Shape SET_SKATING = new Shape("frostiful$setSkating", "(Z)V", List.of(
                "ALOAD 0", "ICONST_0", "ILOAD 1", "INVOKEVIRTUAL " + FROSTIFUL + ".frostiful$setSkateFlag(IZ)V", "RETURN"
    ));
    static final Shape SKATING = new Shape("frostiful$isIceSkating", "()Z", List.of(
                "ALOAD 0", "ICONST_0", "INVOKEVIRTUAL " + FROSTIFUL + ".frostiful$getSkateFlag(I)Z", "IRETURN"
    ));
    static final Shape SET_FLAG = new Shape("frostiful$setSkateFlag", "(IZ)V", List.of(
                "GETSTATIC com/github/thedeathlycow/frostiful/registry/FComponents.ENTITY_COMPONENTS", "ALOAD 0",
                "INVOKEVIRTUAL org/ladysnake/cca/api/v3/component/ComponentKey.get(Ljava/lang/Object;)Lorg/ladysnake/cca/api/v3/component/Component;",
                "CHECKCAST " + SKATE_COMPONENT, "ASTORE 3", "ALOAD 3",
                "INVOKEVIRTUAL " + SKATE_COMPONENT + ".getSkateFlags()B", "ISTORE 4", "ILOAD 2", "IFEQ", "ALOAD 3", "ILOAD 4",
                "ICONST_1", "ILOAD 1", "ISHL", "IOR", "I2B", "INVOKEVIRTUAL " + SKATE_COMPONENT + ".setSkateFlags(B)V",
                "GOTO>RETURN", "ALOAD 3", "ILOAD 4", "ICONST_1", "ILOAD 1", "ISHL", "ICONST_M1", "IXOR", "IAND", "I2B",
                "INVOKEVIRTUAL " + SKATE_COMPONENT + ".setSkateFlags(B)V", "RETURN"
    ));
    static final Shape FLAG = new Shape("frostiful$getSkateFlag", "(I)Z", List.of(
                "GETSTATIC com/github/thedeathlycow/frostiful/registry/FComponents.ENTITY_COMPONENTS", "ALOAD 0",
                "INVOKEVIRTUAL org/ladysnake/cca/api/v3/component/ComponentKey.get(Ljava/lang/Object;)Lorg/ladysnake/cca/api/v3/component/Component;",
                "CHECKCAST " + SKATE_COMPONENT, "INVOKEVIRTUAL " + SKATE_COMPONENT + ".getSkateFlags()B", "ISTORE 2",
                "ILOAD 2", "ICONST_1", "ILOAD 1", "ISHL", "IAND", "IFEQ", "ICONST_1", "GOTO>IRETURN", "ICONST_0", "IRETURN"
    ));
    static final Shape COMPONENT_FLAGS = new Shape("getSkateFlags", "()B", List.of(
                "ALOAD 0", "GETFIELD " + SKATE_COMPONENT + ".skateFlags", "IRETURN"
    ));
    static final Shape SET_COMPONENT_FLAGS = new Shape("setSkateFlags", "(B)V", List.of(
                "ALOAD 0", "GETFIELD " + SKATE_COMPONENT + ".skateFlags", "ILOAD 1", "IF_ICMPEQ>RETURN", "ALOAD 0", "ILOAD 1",
                "PUTFIELD " + SKATE_COMPONENT + ".skateFlags",
                "GETSTATIC com/github/thedeathlycow/frostiful/registry/FComponents.ENTITY_COMPONENTS", "ALOAD 0",
                "GETFIELD " + SKATE_COMPONENT + ".provider",
                "INVOKEVIRTUAL org/ladysnake/cca/api/v3/component/ComponentKey.sync(Ljava/lang/Object;)V", "RETURN"
    ));
    static final Shape POSE = new Shape("frostiful$isInSkatingPose", "(Lnet/minecraft/class_1297;)Z", List.of(
                "GETSTATIC " + SKATER + "$IceSkaterSettings.VALID_POSES_FOR_SKATING", "ALOAD 0",
                "INVOKEVIRTUAL net/minecraft/class_1297.method_18376()Lnet/minecraft/class_4050;",
                "INVOKEINTERFACE java/util/Set.contains(Ljava/lang/Object;)Z", "IRETURN"
    ));

    private FrostifulShapes() {
    }
}
