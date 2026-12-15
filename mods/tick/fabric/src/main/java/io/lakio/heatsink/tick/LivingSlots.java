package io.lakio.heatsink.tick;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.MappingResolver;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Which slot numbers can hold an item for a living entity, as the game answers {@code getSlot}: where an entity's
 * class keeps {@code LivingEntity.getSlot}, a number holds an item only if the game's private
 * {@code getEquipmentSlot} maps it to a piece of equipment; any other number falls to {@code Entity.getSlot},
 * an empty slot. A class that overrides {@code getSlot} (the player, horses, villagers, chest boats) keeps
 * every number (Heatsink R-21).
 */
public final class LivingSlots {

    private static final Logger LOG = LoggerFactory.getLogger("Heatsink: Tick");

    /** (int) EquipmentSlot: {@code LivingEntity.getEquipmentSlot}, or null when it cannot be reached. */
    private static final MethodHandle EQUIPMENT_SLOT;
    /** The name {@code getSlot} has at run time (intermediary in the game, Mojang's in development). */
    private static final String GET_SLOT;

    static {
        MethodHandle equipmentSlot = null;
        String getSlot = null;
        try {
            MappingResolver names = FabricLoader.getInstance().getMappingResolver();
            getSlot = names.mapMethodName("intermediary", "net.minecraft.class_1297", "method_32318", "(I)Lnet/minecraft/class_5630;");
            String equipmentName = names.mapMethodName("intermediary", "net.minecraft.class_1309", "method_32322",
                    "(I)Lnet/minecraft/class_1304;");
            equipmentSlot = MethodHandles.privateLookupIn(LivingEntity.class, MethodHandles.lookup())
                    .findStatic(LivingEntity.class, equipmentName, MethodType.methodType(EquipmentSlot.class, int.class));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            LOG.warn("cannot read the game's equipment slots: apoli walks every slot number of every entity", error);
            equipmentSlot = null;
        }
        EQUIPMENT_SLOT = equipmentSlot;
        GET_SLOT = getSlot;
    }

    /** Per class: whether it keeps the game's {@code LivingEntity.getSlot}. */
    private static final ClassValue<Boolean> GAMES_GET_SLOT = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            try {
                return LivingEntity.class.isAssignableFrom(type)
                        && type.getMethod(GET_SLOT, int.class).getDeclaringClass() == LivingEntity.class;
            } catch (NoSuchMethodException error) {
                LOG.warn("no {}(int) on {}: apoli walks its every slot number", GET_SLOT, type.getName(), error);
                return false;
            }
        }
    };

    /** The same answers, one array read away for the classes that tick (512 places for a pack's entity classes). */
    private static final ClassAnswers KEPT = new ClassAnswers(512, GAMES_GET_SLOT::get);

    private LivingSlots() {
    }

    /** Whether only the equipment's numbers can hold an item for an entity of this class. */
    public static boolean equipmentOnly(Class<?> entityClass) {
        return EQUIPMENT_SLOT != null && KEPT.test(entityClass);
    }

    /** Whether the game maps this number to a piece of equipment. */
    public static boolean isEquipment(int slot) {
        try {
            return (EquipmentSlot) EQUIPMENT_SLOT.invokeExact(slot) != null;
        } catch (RuntimeException | Error thrown) {
            throw thrown;
        } catch (Throwable impossible) {
            throw new IllegalStateException("the game's getEquipmentSlot declares no checked exception", impossible);
        }
    }
}
