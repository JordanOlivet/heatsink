package io.lakio.heatsink.tick;

import io.lakio.heatsink.core.Shape;
import java.util.List;

/**
 * Accessories' capability, read whole where the slot check's patch rests on it, from Accessories 1.1.0-beta.53 (Wildcrest,
 * 2026-12-16): {@code getHolder} asks the check only for a holder not loaded from a tag; the check keys its cache by the
 * entity's UUID and hash, puts only yes in it and answers yes from it; {@code clearValidationCache} empties a side's
 * cache whole; the caches keep an entry 30 s after its last read. That no other method of the mod touches the caches
 * was read in the jar, not checked here.
 */
final class AccessoriesShapes {

    private static final String ACCESSORIES = "io/wispforest/accessories/impl/AccessoriesCapabilityImpl";
    private static final String HOLDER = "io/wispforest/accessories/impl/AccessoriesHolderImpl";

    static final Shape GET_HOLDER = new Shape("getHolder", "()Lio/wispforest/accessories/api/AccessoriesHolder;", List.of(
                "ALOAD 0", "GETFIELD " + ACCESSORIES + ".entity",
                "INVOKESTATIC io/wispforest/accessories/AccessoriesInternals.getHolder(Lnet/minecraft/class_1309;)Lio/wispforest/accessories/api/AccessoriesHolder;",
                "CHECKCAST " + HOLDER, "ASTORE 1", "ALOAD 1", "GETFIELD " + HOLDER + ".loadedFromTag", "IFEQ", "ALOAD 0",
                "GETFIELD " + ACCESSORIES + ".entity",
                "INVOKEVIRTUAL net/minecraft/class_1309.method_37908()Lnet/minecraft/class_1937;",
                "INVOKEVIRTUAL net/minecraft/class_1937.method_8608()Z", "IFEQ", "ALOAD 1", "ALOAD 0",
                "INVOKEVIRTUAL " + HOLDER + ".init(Lio/wispforest/accessories/api/AccessoriesCapability;)V", "GOTO", "ALOAD 0",
                "ICONST_1", "INVOKEVIRTUAL " + ACCESSORIES + ".reset(Z)V", "GOTO", "ALOAD 0", "ALOAD 1",
                "INVOKEVIRTUAL " + ACCESSORIES + ".isEntitySlotsValid(L" + HOLDER + ";)Z", "IFNE", "ALOAD 1", "ALOAD 0",
                "INVOKEVIRTUAL " + HOLDER + ".init(Lio/wispforest/accessories/api/AccessoriesCapability;)V", "ALOAD 1",
                "ARETURN"
    ));
    static final Shape SLOTS_CHECK = new Shape("isEntitySlotsValid", "(L" + HOLDER + ";)Z", List.of(
                "ALOAD 0", "GETFIELD " + ACCESSORIES + ".entity",
                "INVOKEVIRTUAL net/minecraft/class_1309.method_37908()Lnet/minecraft/class_1937;",
                "INVOKEVIRTUAL net/minecraft/class_1937.method_8608()Z", "IFEQ",
                "GETSTATIC " + ACCESSORIES + ".validatedClientEntities", "GOTO",
                "GETSTATIC " + ACCESSORIES + ".validatedServerEntities", "ASTORE 2", "ICONST_2", "ANEWARRAY java/lang/Object",
                "DUP", "ICONST_0", "ALOAD 0", "GETFIELD " + ACCESSORIES + ".entity",
                "INVOKEVIRTUAL net/minecraft/class_1309.method_5667()Ljava/util/UUID;", "AASTORE", "DUP", "ICONST_1",
                "ALOAD 0", "GETFIELD " + ACCESSORIES + ".entity", "INVOKEVIRTUAL net/minecraft/class_1309.hashCode()I",
                "INVOKESTATIC java/lang/Integer.valueOf(I)Ljava/lang/Integer;", "AASTORE",
                "INVOKESTATIC java/util/Objects.hash([Ljava/lang/Object;)I", "ISTORE 3", "ALOAD 2", "ILOAD 3",
                "INVOKESTATIC java/lang/Integer.valueOf(I)Ljava/lang/Integer;",
                "INVOKEINTERFACE com/google/common/cache/Cache.getIfPresent(Ljava/lang/Object;)Ljava/lang/Object;",
                "CHECKCAST java/lang/Boolean", "ASTORE 4", "ALOAD 4", "IFNULL", "ALOAD 4",
                "INVOKEVIRTUAL java/lang/Boolean.booleanValue()Z", "IFEQ", "ICONST_1", "IRETURN", "ALOAD 2", "ILOAD 3",
                "INVOKESTATIC java/lang/Integer.valueOf(I)Ljava/lang/Integer;",
                "INVOKEINTERFACE com/google/common/cache/Cache.invalidate(Ljava/lang/Object;)V", "ALOAD 1",
                "INVOKEVIRTUAL " + HOLDER + ".getSlotContainers()Ljava/util/Map;", "ASTORE 5", "ALOAD 0",
                "GETFIELD " + ACCESSORIES + ".entity",
                "INVOKESTATIC io/wispforest/accessories/data/EntitySlotLoader.getEntitySlots(Lnet/minecraft/class_1309;)Ljava/util/Map;",
                "ASTORE 6", "ALOAD 5", "INVOKEINTERFACE java/util/Map.size()I", "ALOAD 6",
                "INVOKEINTERFACE java/util/Map.size()I", "IF_ICMPNE", "ICONST_1", "GOTO", "ICONST_0",
                "INVOKESTATIC java/lang/Boolean.valueOf(Z)Ljava/lang/Boolean;", "ASTORE 4", "ALOAD 4",
                "INVOKEVIRTUAL java/lang/Boolean.booleanValue()Z", "IFEQ", "ALOAD 2", "ILOAD 3",
                "INVOKESTATIC java/lang/Integer.valueOf(I)Ljava/lang/Integer;", "ICONST_1",
                "INVOKESTATIC java/lang/Boolean.valueOf(Z)Ljava/lang/Boolean;",
                "INVOKEINTERFACE com/google/common/cache/Cache.put(Ljava/lang/Object;Ljava/lang/Object;)V", "ALOAD 4",
                "INVOKEVIRTUAL java/lang/Boolean.booleanValue()Z", "IRETURN"
    ));
    static final Shape CLEAR = new Shape("clearValidationCache", "(Z)V", List.of(
                "ILOAD 0", "IFEQ", "GETSTATIC " + ACCESSORIES + ".validatedClientEntities", "GOTO",
                "GETSTATIC " + ACCESSORIES + ".validatedServerEntities",
                "INVOKEINTERFACE com/google/common/cache/Cache.invalidateAll()V", "RETURN"
    ));
    static final Shape CACHES = new Shape("<clinit>", "()V", List.of(
                "INVOKESTATIC com/mojang/logging/LogUtils.getLogger()Lorg/slf4j/Logger;",
                "PUTSTATIC " + ACCESSORIES + ".LOGGER",
                "INVOKESTATIC com/google/common/cache/CacheBuilder.newBuilder()Lcom/google/common/cache/CacheBuilder;",
                "LDC 30", "INVOKESTATIC java/time/Duration.ofSeconds(J)Ljava/time/Duration;",
                "INVOKEVIRTUAL com/google/common/cache/CacheBuilder.expireAfterAccess(Ljava/time/Duration;)Lcom/google/common/cache/CacheBuilder;",
                "INVOKEVIRTUAL com/google/common/cache/CacheBuilder.build()Lcom/google/common/cache/Cache;",
                "PUTSTATIC " + ACCESSORIES + ".validatedServerEntities",
                "INVOKESTATIC com/google/common/cache/CacheBuilder.newBuilder()Lcom/google/common/cache/CacheBuilder;",
                "LDC 30", "INVOKESTATIC java/time/Duration.ofSeconds(J)Ljava/time/Duration;",
                "INVOKEVIRTUAL com/google/common/cache/CacheBuilder.expireAfterAccess(Ljava/time/Duration;)Lcom/google/common/cache/CacheBuilder;",
                "INVOKEVIRTUAL com/google/common/cache/CacheBuilder.build()Lcom/google/common/cache/Cache;",
                "PUTSTATIC " + ACCESSORIES + ".validatedClientEntities", "RETURN"
    ));

    private AccessoriesShapes() {
    }
}
