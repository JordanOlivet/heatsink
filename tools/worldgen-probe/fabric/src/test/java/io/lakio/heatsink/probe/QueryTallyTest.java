package io.lakio.heatsink.probe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class QueryTallyTest {

    private static QueryTally.Query height(int x, int z) {
        return new QueryTally.Query(1, "height:WORLD_SURFACE_WG", x, z, -64, 384, 7);
    }

    @Test
    void aQueryAskedAgainIsARepeat() {
        QueryTally tally = new QueryTally(1000);
        tally.record(height(10, 20));
        tally.record(height(10, 20));
        tally.record(height(11, 20));
        assertEquals("worldgen-probe: height and column queries 3, distinct 2, repeated 1 (33.3 %)", tally.summary());
    }

    @Test
    void anotherHeightmapOrGeneratorIsAnotherQuery() {
        QueryTally tally = new QueryTally(1000);
        tally.record(height(10, 20));
        tally.record(new QueryTally.Query(1, "column", 10, 20, -64, 384, 7));
        tally.record(new QueryTally.Query(2, "height:WORLD_SURFACE_WG", 10, 20, -64, 384, 7));
        assertEquals("worldgen-probe: height and column queries 3, distinct 3, repeated 0 (0.0 %)", tally.summary());
    }

    @Test
    void theSummaryComesEveryIntervalOfQueries() {
        QueryTally tally = new QueryTally(2);
        assertNull(tally.record(height(1, 1)));
        assertEquals("worldgen-probe: height and column queries 2, distinct 1, repeated 1 (50.0 %)", tally.record(height(1, 1)));
    }
}
