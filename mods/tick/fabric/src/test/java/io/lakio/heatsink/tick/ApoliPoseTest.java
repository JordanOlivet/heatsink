package io.lakio.heatsink.tick;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class ApoliPoseTest {

    private enum Stance { STANDING, CROUCHING, DYING }

    /** apoli's own test, as its PosePowerType writes it: the Optional of the held pose mapped through pose::equals. */
    private static boolean asApoliAsks(Stance held, Stance pose) {
        return Optional.ofNullable(held).map(pose::equals).orElse(false);
    }

    @Test
    void theFieldsComparisonAnswersAsApolisOptionalDoes() {
        Stance[] helds = {null, Stance.STANDING, Stance.CROUCHING, Stance.DYING};
        for (Stance held : helds) {
            for (Stance pose : Stance.values()) {
                assertEquals(asApoliAsks(held, pose), ApoliPose.holds(held, pose), held + " asked for " + pose);
            }
        }
    }
}
