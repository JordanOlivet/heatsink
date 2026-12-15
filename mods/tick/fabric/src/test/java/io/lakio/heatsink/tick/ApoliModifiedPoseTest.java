package io.lakio.heatsink.tick;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ApoliModifiedPoseTest {

    private enum Stance { STANDING, CROUCHING }

    @Test
    void theHeldPoseIsTheOneAsked() {
        assertTrue(ApoliModifiedPose.same(Stance.CROUCHING, Stance.CROUCHING));
    }

    @Test
    void anotherPoseIsNot() {
        assertFalse(ApoliModifiedPose.same(Stance.STANDING, Stance.CROUCHING));
    }

    // Most entities hold no modified pose: apoli's Optional is then empty, and its answer false.
    @Test
    void anEntityWithoutAModifiedPoseHasNone() {
        assertFalse(ApoliModifiedPose.same(null, Stance.CROUCHING));
    }
}
