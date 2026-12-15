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

    public static final int NO_COMPONENT = 0;
    public static final int NO_POWER = 1;
    public static final int SOME_POWER = 2;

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
        return state(entity) != SOME_POWER;
    }

    /**
     * What the entity holds: {@link #NO_COMPONENT}, {@link #NO_POWER} (apoli's own component, its table empty), or
     * {@link #SOME_POWER}, also when apoli cannot be reached, so its own code decides.
     */
    public static int state(Entity entity) {
        if (COMPONENT == null) {
            return SOME_POWER;
        }
        try {
            Object component = COMPONENT.invokeExact(entity);
            Map<?, ?> table = component != null && component.getClass() == COMPONENT_IMPL
                    ? (Map<?, ?>) POWERS.invokeExact(component) : null;
            return state(component, table);
        } catch (RuntimeException | Error thrown) {
            // apoli's own failure, which its code would have met the same way.
            throw thrown;
        } catch (Throwable impossible) {
            throw new IllegalStateException("apoli's getNullable declares no checked exception", impossible);
        }
    }

    /** The table of the entity a thread is reading the attributes of, kept while its reads follow each other. */
    private static final OwnerMemo OF_THE_OWNER_READ = new OwnerMemo(ApoliPowerTable::tableOf);

    /** The table of powers of an attribute's owner, or null when there is none to read. */
    public static Map<?, ?> ofOwner(Entity owner) {
        return OF_THE_OWNER_READ.of(owner);
    }

    /** The entity's table of powers, apoli's own component's, or null when there is none to read. */
    private static Map<?, ?> tableOf(Object owner) {
        if (COMPONENT == null) {
            return null;
        }
        try {
            Object component = COMPONENT.invokeExact((Entity) owner);
            return component != null && component.getClass() == COMPONENT_IMPL ? (Map<?, ?>) POWERS.invokeExact(component) : null;
        } catch (RuntimeException | Error thrown) {
            throw thrown;
        } catch (Throwable impossible) {
            throw new IllegalStateException("apoli's getNullable declares no checked exception", impossible);
        }
    }

    /** The pure rule: no component; a table read and empty; anything else holds powers, as far as is known. */
    static int state(Object component, Map<?, ?> powers) {
        if (component == null) {
            return NO_COMPONENT;
        }
        return powers != null && powers.isEmpty() ? NO_POWER : SOME_POWER;
    }
}
