package io.lakio.heatsink.tick;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The pose apoli's powers set on an entity, read from the field apoli's mixin adds to {@code Entity} (ADR-007: by
 * name, no compile dependency). apoli's own test asks the entity as its {@code ModifiedPoseHolder} interface: a
 * type test against an interface, which Java 21 answers by walking the class's interfaces, more than a hundred on
 * a creature of a large pack, then an {@code Optional} mapped through a lambda. The field gives the same answer
 * with one read (Heatsink R-21).
 */
public final class ApoliModifiedPose {

    public static final int UNKNOWN = -1;
    public static final int NO = 0;
    public static final int YES = 1;

    private static final Logger LOG = LoggerFactory.getLogger("Heatsink: Tick");

    /** (Entity) Object: the entity's {@code apoli$modifiedEntityPose}, or null when it cannot be reached. */
    private static final MethodHandle MODIFIED_POSE;

    static {
        MethodHandle modifiedPose = null;
        try {
            modifiedPose = MethodHandles.privateLookupIn(Entity.class, MethodHandles.lookup())
                    .findGetter(Entity.class, "apoli$modifiedEntityPose", Pose.class)
                    .asType(MethodType.methodType(Object.class, Entity.class));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            LOG.warn("cannot read the pose apoli sets on an entity: the patch of its pose test steps aside", error);
        }
        MODIFIED_POSE = modifiedPose;
    }

    private ApoliModifiedPose() {
    }

    /**
     * Whether the entity's modified pose is this one: {@link #YES}, {@link #NO}, or {@link #UNKNOWN} where apoli's
     * own test has to answer (apoli cannot be reached; no entity, which it answers false; no pose, which it refuses).
     */
    public static int is(Entity entity, Pose pose) {
        if (MODIFIED_POSE == null || entity == null || pose == null) {
            return UNKNOWN;
        }
        try {
            Object held = MODIFIED_POSE.invokeExact(entity);
            return same(held, pose) ? YES : NO;
        } catch (RuntimeException | Error thrown) {
            throw thrown;
        } catch (Throwable impossible) {
            throw new IllegalStateException("a field read declares no checked exception", impossible);
        }
    }

    /** The pure rule: the held pose is this very one; an enum's equals is its identity, and no held pose is none. */
    static boolean same(Object held, Object pose) {
        return held == pose;
    }
}
