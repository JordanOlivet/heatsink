package io.lakio.heatsink.tick;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * apoli's attribute powers, reached by name (ADR-007: no compile dependency on apoli). apoli's handler on
 * each attribute read lists the owner's ModifyAttribute power types, keeps those whose attribute is this one
 * (compared by reference) and returns the value as it is when they give no modifier. When none of them
 * targets this attribute, the answer is known before any stream is built.
 */
public final class ApoliPowers {

    private static final Logger LOG = LoggerFactory.getLogger("Heatsink: Tick");

    /** (Entity, Class) List: {@code PowerHolderComponent.getPowerTypes}, or null when it cannot be reached. */
    private static final MethodHandle POWER_TYPES;
    /** (Object) Object: {@code apoli$getOwner}, which apoli's mixin adds to AttributeInstance. */
    private static final MethodHandle OWNER;
    /** (Object) Object: {@code ModifyAttributePowerType.getAttribute}. */
    private static final MethodHandle ATTRIBUTE_OF;
    private static final Class<?> MODIFY_ATTRIBUTE;

    static {
        MethodHandle powerTypes = null;
        MethodHandle owner = null;
        MethodHandle attributeOf = null;
        Class<?> modifyAttribute = null;
        try {
            ClassLoader loader = ApoliPowers.class.getClassLoader();
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            Class<?> holder = Class.forName("io.github.apace100.apoli.component.PowerHolderComponent", false, loader);
            modifyAttribute = Class.forName("io.github.apace100.apoli.power.type.ModifyAttributePowerType", false, loader);
            powerTypes = lookup.findStatic(holder, "getPowerTypes", MethodType.methodType(List.class, Entity.class, Class.class));
            attributeOf = lookup.findVirtual(modifyAttribute, "getAttribute", MethodType.methodType(Holder.class))
                    .asType(MethodType.methodType(Object.class, Object.class));
            // Found at run time: the method exists only once apoli's mixin is merged into the class.
            owner = lookup.findVirtual(AttributeInstance.class, "apoli$getOwner", MethodType.methodType(Entity.class))
                    .asType(MethodType.methodType(Object.class, Object.class));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            LOG.warn("cannot reach apoli's attribute powers: the patch of its attribute handler steps aside", error);
            powerTypes = null;
        }
        POWER_TYPES = owner == null ? null : powerTypes;
        OWNER = owner;
        ATTRIBUTE_OF = attributeOf;
        MODIFY_ATTRIBUTE = modifyAttribute;
    }

    private ApoliPowers() {
    }

    /**
     * Whether none of the instance's owner's ModifyAttribute power types targets the attribute: apoli's
     * handler then returns the value as it is. False when apoli cannot be reached, so its handler runs as written.
     */
    public static boolean noneTargets(AttributeInstance instance, Holder<Attribute> attribute) {
        if (POWER_TYPES == null) {
            return false;
        }
        try {
            // invokeExact needs the call site's type to be the handle's, (Object) Object: the cast comes after.
            Object found = OWNER.invokeExact((Object) instance);
            Entity owner = (Entity) found;
            List<?> powers = (List<?>) POWER_TYPES.invokeExact(owner, MODIFY_ATTRIBUTE);
            return noneTargets(powers, attribute, ApoliPowers::attributeOf);
        } catch (RuntimeException | Error thrown) {
            // apoli's own failure, which its handler would have met the same way.
            throw thrown;
        } catch (Throwable impossible) {
            throw new IllegalStateException("apoli's getPowerTypes and apoli$getOwner declare no checked exception", impossible);
        }
    }

    /** The pure rule: no power whose attribute is this very one (by reference, as apoli compares). */
    static boolean noneTargets(List<?> powers, Object attribute, Function<Object, Object> attributeOf) {
        for (Object power : powers) {
            if (attributeOf.apply(power) == attribute) {
                return false;
            }
        }
        return true;
    }

    private static Object attributeOf(Object power) {
        try {
            return ATTRIBUTE_OF.invokeExact(power);
        } catch (RuntimeException | Error thrown) {
            throw thrown;
        } catch (Throwable impossible) {
            throw new IllegalStateException("apoli's getAttribute declared no checked exception", impossible);
        }
    }
}
