package io.lakio.heatsink.tick;

import it.unimi.dsi.fastutil.ints.IntIterator;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.IntPredicate;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.MappingResolver;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SlotAccess;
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

    /** The numbers the game maps to a piece of equipment; asked only once {@link #equipmentOnly} said yes. */
    public static final IntPredicate EQUIPMENT = LivingSlots::isEquipment;

    /** Per class, worked out at the first entity of the class; classes are never unloaded in the game. */
    private static final Map<Class<?>, Boolean> ANSWERS = new ConcurrentHashMap<>();
    /** The same answers, one array read away for the classes that tick (512 places for a pack's entity classes). */
    private static final ClassAnswers KEPT = new ClassAnswers(512);

    private LivingSlots() {
    }

    /** Whether only the equipment's numbers, among these, can hold an item for an entity of this entity's class. */
    public static boolean equipmentOnly(Entity entity, FrozenSlots slots) {
        if (EQUIPMENT_SLOT == null) {
            return false;
        }
        Class<?> type = entity.getClass();
        int known = KEPT.known(type);
        if (known == ClassAnswers.UNKNOWN) {
            boolean answer = ANSWERS.computeIfAbsent(type, unknown -> keepsTheGamesSlots(entity, slots));
            KEPT.keep(type, answer);
            return answer;
        }
        return known == ClassAnswers.YES;
    }

    /**
     * The class keeps LivingEntity.getSlot, and with this entity that method gives the empty slot for every number
     * that is no equipment: another mod's code merged into getSlot would give its own slots there, and its
     * entities then keep every number.
     */
    private static boolean keepsTheGamesSlots(Entity entity, FrozenSlots slots) {
        Class<?> type = entity.getClass();
        try {
            if (!KeptMethod.keeps(type, LivingEntity.class, GET_SLOT, int.class)) {
                return false;
            }
        } catch (LinkageError unreadable) {
            LOG.warn("cannot read the methods of {}: apoli walks its every slot number", type.getName(), unreadable);
            return false;
        }
        IntIterator numbers = slots.iterator();
        while (numbers.hasNext()) {
            int number = numbers.nextInt();
            if (!isEquipment(number) && entity.getSlot(number) != SlotAccess.NULL) {
                LOG.warn("{} keeps the game's getSlot, which gives a slot for the number {} that is no equipment:"
                        + " apoli walks its every slot number", type.getName(), number);
                return false;
            }
        }
        return true;
    }

    private static boolean isEquipment(int slot) {
        try {
            return (EquipmentSlot) EQUIPMENT_SLOT.invokeExact(slot) != null;
        } catch (RuntimeException | Error thrown) {
            throw thrown;
        } catch (Throwable impossible) {
            throw new IllegalStateException("the game's getEquipmentSlot declares no checked exception", impossible);
        }
    }
}
