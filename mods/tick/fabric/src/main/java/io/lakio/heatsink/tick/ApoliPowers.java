package io.lakio.heatsink.tick;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attribute;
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
    /** (Object) Object: {@code ModifyAttributePowerType.getAttribute}. */
    private static final MethodHandle ATTRIBUTE_OF;

    static {
        MethodHandle powerTypes = null;
        MethodHandle attributeOf = null;
        try {
            ClassLoader loader = ApoliPowers.class.getClassLoader();
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            Class<?> holder = Class.forName("io.github.apace100.apoli.component.PowerHolderComponent", false, loader);
            Class<?> modifyAttribute = Class.forName("io.github.apace100.apoli.power.type.ModifyAttributePowerType", false, loader);
            powerTypes = lookup.findStatic(holder, "getPowerTypes", MethodType.methodType(List.class, Entity.class, Class.class));
            attributeOf = lookup.findVirtual(modifyAttribute, "getAttribute", MethodType.methodType(Holder.class))
                    .asType(MethodType.methodType(Object.class, Object.class));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            LOG.error("cannot reach apoli's attribute powers, though their shape fits: the attribute handler's patch"
                    + " answers only for owners without powers, and fails on the first owner that holds one", error);
            powerTypes = null;
        }
        POWER_TYPES = powerTypes;
        ATTRIBUTE_OF = attributeOf;
    }

    private ApoliPowers() {
    }

    /** apoli's own listing of the owner's power types of a class, as its handler asks it. */
    public static List<?> powerTypes(Entity owner, Class<?> type) {
        if (POWER_TYPES == null) {
            // The patch replaced the handler's own call, so nothing else can list them: said at the first owner
            // that needs it, not hidden behind an empty list that would drop its powers.
            throw new IllegalStateException("apoli's getPowerTypes has the shape the patch was written against but could not be reached:"
                    + " report this to Heatsink; without Heatsink: Tick the game runs as it did");
        }
        try {
            return (List<?>) POWER_TYPES.invokeExact(owner, type);
        } catch (RuntimeException | Error thrown) {
            // apoli's own failure, which its handler would have met the same way.
            throw thrown;
        } catch (Throwable impossible) {
            throw new IllegalStateException("apoli's getPowerTypes declares no checked exception", impossible);
        }
    }

    /** Whether none of these ModifyAttribute power types targets the attribute: apoli's handler then returns the value as it is. */
    public static boolean noneTargets(List<?> powers, Holder<Attribute> attribute) {
        return noneTargets(powers, attribute, ApoliPowers::attributeOf);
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
