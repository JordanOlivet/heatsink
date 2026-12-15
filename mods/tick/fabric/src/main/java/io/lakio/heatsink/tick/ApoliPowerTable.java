package io.lakio.heatsink.tick;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.Map;
import net.minecraft.world.entity.Entity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Whether an entity holds no apoli power at all, read by name (ADR-007: no compile dependency on apoli): its
 * power holder component is absent, or the component's own table of powers is empty. Every listing of power
 * types apoli makes for such an entity comes out empty.
 */
public final class ApoliPowerTable {

    private static final Logger LOG = LoggerFactory.getLogger("Heatsink: Tick");

    /** (Entity) Object: {@code PowerHolderComponent.getNullable}, or null when apoli cannot be reached. */
    private static final MethodHandle COMPONENT;
    /** apoli's own component class, whose private table of powers {@link #POWERS} reads. */
    private static final Class<?> COMPONENT_IMPL;
    /** (Object) Map: the component's {@code powers} map. */
    private static final MethodHandle POWERS;

    static {
        MethodHandle component = null;
        MethodHandle powers = null;
        Class<?> componentImpl = null;
        try {
            ClassLoader loader = ApoliPowerTable.class.getClassLoader();
            Class<?> holder = Class.forName("io.github.apace100.apoli.component.PowerHolderComponent", false, loader);
            componentImpl = Class.forName("io.github.apace100.apoli.component.PowerHolderComponentImpl", false, loader);
            component = MethodHandles.publicLookup()
                    .findStatic(holder, "getNullable", MethodType.methodType(holder, Entity.class))
                    .asType(MethodType.methodType(Object.class, Entity.class));
            powers = MethodHandles.privateLookupIn(componentImpl, MethodHandles.lookup())
                    .findGetter(componentImpl, "powers", Map.class)
                    .asType(MethodType.methodType(Map.class, Object.class));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            LOG.warn("cannot read apoli's table of powers: the patch that needs it steps aside", error);
            component = null;
        }
        COMPONENT = component;
        COMPONENT_IMPL = componentImpl;
        POWERS = powers;
    }

    private ApoliPowerTable() {
    }

    /** Whether the entity holds no power; false when apoli cannot be reached, so its own code decides. */
    public static boolean holdsNoPower(Entity entity) {
        if (COMPONENT == null) {
            return false;
        }
        try {
            Object component = COMPONENT.invokeExact(entity);
            Map<?, ?> table = component != null && component.getClass() == COMPONENT_IMPL
                    ? (Map<?, ?>) POWERS.invokeExact(component) : null;
            return holdsNoPower(component, table);
        } catch (RuntimeException | Error thrown) {
            // apoli's own failure, which its code would have met the same way.
            throw thrown;
        } catch (Throwable impossible) {
            throw new IllegalStateException("apoli's getNullable declares no checked exception", impossible);
        }
    }

    /** The pure rule: no component, or a table read and empty. */
    static boolean holdsNoPower(Object component, Map<?, ?> powers) {
        return component == null || powers != null && powers.isEmpty();
    }
}
