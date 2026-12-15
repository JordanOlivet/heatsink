package io.lakio.heatsink.probe;

import io.lakio.heatsink.probe.AttributeTally.Holding;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.List;
import java.util.Optional;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** What an attribute's owner holds of apoli's powers, read by name: the probe has no compile dependency on apoli (R-21). */
final class ApoliHoldings {

    private static final Logger LOGGER = LoggerFactory.getLogger("heatsink_worldgen_probe");
    private static final MethodHandle OWNER;
    private static final MethodHandle COMPONENT;
    private static final MethodHandle POWER_TYPES;
    private static final MethodHandle ATTRIBUTE_OF;
    private static final Class<?> POWER_TYPE;
    private static final Class<?> MODIFY_ATTRIBUTE;

    static {
        MethodHandle owner = null;
        MethodHandle component = null;
        MethodHandle powerTypes = null;
        MethodHandle attributeOf = null;
        Class<?> powerType = null;
        Class<?> modifyAttribute = null;
        // A pack without apoli is an expected case: one line, no stack trace.
        if (!FabricLoader.getInstance().isModLoaded("apoli")) {
            LOGGER.info("worldgen-probe: apoli is not loaded, attribute reads are counted without their owners");
        } else try {
            ClassLoader loader = ApoliHoldings.class.getClassLoader();
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            Class<?> holder = Class.forName("io.github.apace100.apoli.component.PowerHolderComponent", false, loader);
            powerType = Class.forName("io.github.apace100.apoli.power.type.PowerType", false, loader);
            modifyAttribute = Class.forName("io.github.apace100.apoli.power.type.ModifyAttributePowerType", false, loader);
            owner = lookup.findVirtual(AttributeInstance.class, "apoli$getOwner", MethodType.methodType(Entity.class));
            component = lookup.findStatic(holder, "getOptional", MethodType.methodType(Optional.class, Entity.class));
            powerTypes = lookup.findVirtual(holder, "getPowerTypes", MethodType.methodType(List.class, Class.class, boolean.class));
            attributeOf = lookup.findVirtual(modifyAttribute, "getAttribute", MethodType.methodType(Holder.class));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            LOGGER.warn("worldgen-probe: cannot reach apoli's powers though it is loaded, attribute reads are counted without their owners", error);
            owner = null;
        }
        OWNER = owner;
        COMPONENT = component;
        POWER_TYPES = powerTypes;
        ATTRIBUTE_OF = attributeOf;
        POWER_TYPE = powerType;
        MODIFY_ATTRIBUTE = modifyAttribute;
    }

    private ApoliHoldings() {
    }

    /** Whether apoli could be read: without it, every read counts as having no owner. */
    static boolean reachable() {
        return OWNER != null;
    }

    /** The owner of the instance, or null. */
    static Entity owner(AttributeInstance instance) {
        try {
            return OWNER == null ? null : (Entity) OWNER.invoke(instance);
        } catch (RuntimeException | Error thrown) {
            // apoli's own failure, as the game would have met it.
            throw thrown;
        } catch (Throwable impossible) {
            throw new IllegalStateException("apoli$getOwner declares no checked exception", impossible);
        }
    }

    /** What the owner holds for this attribute, counting inactive powers too. */
    static Holding holding(Entity owner, Holder<?> attribute) {
        if (owner == null) {
            return Holding.NO_OWNER;
        }
        try {
            Optional<?> component = (Optional<?>) COMPONENT.invoke(owner);
            if (component.isEmpty()) {
                return Holding.NO_COMPONENT;
            }
            if (((List<?>) POWER_TYPES.invoke(component.get(), POWER_TYPE, true)).isEmpty()) {
                return Holding.NO_POWERS;
            }
            List<?> modifying = (List<?>) POWER_TYPES.invoke(component.get(), MODIFY_ATTRIBUTE, true);
            if (modifying.isEmpty()) {
                return Holding.NO_MODIFY_POWER;
            }
            for (Object power : modifying) {
                if (ATTRIBUTE_OF.invoke(power) == attribute) {
                    return Holding.ONE_TARGETS;
                }
            }
            return Holding.NONE_TARGETS;
        } catch (RuntimeException | Error thrown) {
            throw thrown;
        } catch (Throwable impossible) {
            throw new IllegalStateException("apoli's power listing declares no checked exception, for the owner " + owner + " and " + attribute,
                    impossible);
        }
    }
}
