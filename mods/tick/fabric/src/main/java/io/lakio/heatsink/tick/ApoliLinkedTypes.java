package io.lakio.heatsink.tick;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.world.entity.Entity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * apoli links each entity type to the entity whose type was last asked on the thread, for its type tag powers:
 * on each {@code Entity.getType}, its handler stores a new weak reference to the entity in the type's thread
 * local, even when the thread local already holds that entity. Read by name (ADR-007: no compile dependency
 * on apoli): {@code apoli$getEntity} returns the entity the thread local holds.
 */
public final class ApoliLinkedTypes {

    private static final Logger LOG = LoggerFactory.getLogger("Heatsink: Tick");

    /** (Object) Object: {@code EntityLinkedType.apoli$getEntity}, or null when it cannot be reached. */
    private static final MethodHandle CURRENT_ENTITY;
    private static final Class<?> LINKED_TYPE;

    static {
        MethodHandle currentEntity = null;
        Class<?> linkedType = null;
        try {
            linkedType = Class.forName("io.github.apace100.apoli.access.EntityLinkedType", false,
                    ApoliLinkedTypes.class.getClassLoader());
            currentEntity = MethodHandles.publicLookup()
                    .findVirtual(linkedType, "apoli$getEntity", MethodType.methodType(Entity.class))
                    .asType(MethodType.methodType(Object.class, Object.class));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            LOG.warn("cannot reach apoli's linked entity types: the patch of its getType handler steps aside", error);
            currentEntity = null;
        }
        CURRENT_ENTITY = currentEntity;
        LINKED_TYPE = linkedType;
    }

    private ApoliLinkedTypes() {
    }

    /**
     * Whether the type already holds this entity on the calling thread: apoli's handler would then store a
     * weak reference to the entity it already holds. False when apoli cannot be reached, so its handler runs.
     */
    public static boolean alreadyLinked(Object type, Entity entity) {
        if (CURRENT_ENTITY == null || !LINKED_TYPE.isInstance(type)) {
            return false;
        }
        try {
            Object current = CURRENT_ENTITY.invokeExact(type);
            return sameEntity(current, entity);
        } catch (RuntimeException | Error thrown) {
            // apoli's own failure, which its handler would have met the same way.
            throw thrown;
        } catch (Throwable impossible) {
            throw new IllegalStateException("apoli's apoli$getEntity declares no checked exception", impossible);
        }
    }

    /** The pure rule: the entity the type holds is this very one (by reference, as apoli reads it back). */
    static boolean sameEntity(Object current, Object entity) {
        return current != null && current == entity;
    }
}
