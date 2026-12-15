package io.lakio.heatsink.tick;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

class ApoliPowerTableTest {

    @Test
    void anEntityWithoutApolisComponentHasNone() {
        assertEquals(ApoliPowerTable.NO_COMPONENT, ApoliPowerTable.state(null, null));
    }

    @Test
    void anEmptyTableOfPowersIsEmpty() {
        assertEquals(ApoliPowerTable.NO_POWER, ApoliPowerTable.state(new Object(), Map.of()));
    }

    @Test
    void aTableWithAPowerHoldsOne() {
        assertEquals(ApoliPowerTable.SOME_POWER, ApoliPowerTable.state(new Object(), Map.of("power", "type")));
    }

    // A component of another class than apoli's own: its table cannot be read, so apoli's own listing decides.
    @Test
    void aComponentWhoseTableCannotBeReadIsTakenToHoldPowers() {
        assertEquals(ApoliPowerTable.SOME_POWER, ApoliPowerTable.state(new Object(), null));
    }
}
