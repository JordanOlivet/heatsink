package io.lakio.heatsink.tick;

/**
 * Whether the pose apoli's powers set on an entity is a given one. apoli asks it as the Optional of the entity's
 * field mapped through {@code pose::equals}, false when empty; a pose is an enum constant, whose equals is its
 * identity, so the field's comparison with the pose answers the same (Heatsink R-21).
 */
public final class ApoliPose {

    private ApoliPose() {
    }

    /** @param held the entity's modified pose, or null when no power set one */
    public static boolean holds(Object held, Object pose) {
        return held == pose;
    }
}
