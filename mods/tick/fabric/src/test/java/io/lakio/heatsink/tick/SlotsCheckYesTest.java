package io.lakio.heatsink.tick;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class SlotsCheckYesTest {

    private static final UUID UUID_OF_THE_ENTITY = UUID.fromString("0b6a1f6e-6f4e-4c8a-9d34-6c2f0e7d5a11");
    private static final long AT = 1_000_000_000L;
    private final SlotsCheckYes yes = new SlotsCheckYes(UUID_OF_THE_ENTITY, 42, AT, 6);

    @Test
    void holdsForTheSameKeyAndEpochWhileFresh() {
        assertTrue(yes.holds(UUID_OF_THE_ENTITY, 42, AT, 6));
        assertTrue(yes.holds(UUID_OF_THE_ENTITY, 42, AT + SlotsCheckYes.KEPT_NANOS - 1, 6));
    }

    @Test
    void isStaleOnceItsTimeIsOver() {
        assertFalse(yes.holds(UUID_OF_THE_ENTITY, 42, AT + SlotsCheckYes.KEPT_NANOS, 6));
    }

    // An equal UUID would give the mod the same key: the test by identity is cheaper, and stricter.
    @Test
    void isStaleForAnotherUuidObjectOrHash() {
        assertFalse(yes.holds(new UUID(UUID_OF_THE_ENTITY.getMostSignificantBits(), UUID_OF_THE_ENTITY.getLeastSignificantBits()), 42, AT, 6));
        assertFalse(yes.holds(UUID_OF_THE_ENTITY, 43, AT, 6));
    }

    @Test
    void isStaleOnceTheModEmptiedItsCache() {
        assertFalse(yes.holds(UUID_OF_THE_ENTITY, 42, AT, 7));
    }
}
