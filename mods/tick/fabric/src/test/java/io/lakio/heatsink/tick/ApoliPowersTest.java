package io.lakio.heatsink.tick;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ApoliPowersTest {

    private static final Object SPEED = new Object();
    private static final Object HEALTH = new Object();

    @Test
    void noPowerTargetsAnAttributeWhenThereIsNoPower() {
        assertTrue(ApoliPowers.noneTargets(List.of(), SPEED, power -> SPEED));
    }

    @Test
    void aPowerOnAnotherAttributeDoesNotTargetThisOne() {
        Map<String, Object> attributes = Map.of("faster", SPEED);

        assertTrue(ApoliPowers.noneTargets(List.of("faster"), HEALTH, attributes::get));
    }

    @Test
    void aPowerOnThisAttributeTargetsIt() {
        Map<String, Object> attributes = Map.of("faster", SPEED, "tougher", HEALTH);

        assertFalse(ApoliPowers.noneTargets(List.of("faster", "tougher"), HEALTH, attributes::get));
    }

    // apoli compares the attributes by reference: an equal but distinct holder is another attribute.
    @Test
    void attributesAreComparedByReference() {
        String held = new String("health");
        String equalButDistinct = new String("health");

        assertTrue(ApoliPowers.noneTargets(List.of("power"), equalButDistinct, power -> held));
    }
}
