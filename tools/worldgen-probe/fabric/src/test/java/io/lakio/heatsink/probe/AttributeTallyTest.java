package io.lakio.heatsink.probe;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.lakio.heatsink.probe.AttributeTally.Holding;
import org.junit.jupiter.api.Test;

class AttributeTallyTest {

    @Test
    void theSummaryGivesReadsATickAndEachHolding() {
        AttributeTally tally = new AttributeTally();
        tally.tick();
        tally.tick();
        tally.record(true, Holding.NONE_TARGETS);
        tally.record(false, Holding.NO_POWERS);
        tally.record(false, Holding.NO_POWERS);
        tally.record(false, Holding.ONE_TARGETS);
        assertEquals("worldgen-probe: attribute reads on the server thread 4 in 2 ticks (2 a tick); by players 1 (25.0 %);"
                + " no owner 0 (0.0 %); no component 0 (0.0 %); no powers 2 (50.0 %); no modify power 0 (0.0 %);"
                + " none targets 1 (25.0 %); one targets 1 (25.0 %)", tally.summary());
    }
}
