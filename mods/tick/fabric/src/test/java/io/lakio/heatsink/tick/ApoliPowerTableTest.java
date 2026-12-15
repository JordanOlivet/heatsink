package io.lakio.heatsink.tick;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

class ApoliPowerTableTest {

    @Test
    void anEntityWithoutApolisComponentHoldsNoPower() {
        assertTrue(ApoliPowerTable.holdsNoPower(null, null));
    }

    @Test
    void anEmptyTableOfPowersHoldsNoPower() {
        assertTrue(ApoliPowerTable.holdsNoPower(new Object(), Map.of()));
    }

    @Test
    void aTableWithAPowerHoldsOne() {
        assertFalse(ApoliPowerTable.holdsNoPower(new Object(), Map.of("power", "type")));
    }

    // A component of another class than apoli's own: its table cannot be read, so apoli's own listing decides.
    @Test
    void aComponentWhoseTableCannotBeReadIsNotKnownEmpty() {
        assertFalse(ApoliPowerTable.holdsNoPower(new Object(), null));
    }
}
