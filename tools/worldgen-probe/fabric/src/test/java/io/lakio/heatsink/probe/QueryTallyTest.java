package io.lakio.heatsink.probe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class QueryTallyTest {

    private static QueryTally.Query height(String predicate, int x, int z) {
        return new QueryTally.Query(1, "height:" + predicate, x, z, -64, 384, 7);
    }

    private static QueryTally.Query column(int x, int z) {
        return new QueryTally.Query(1, "column", x, z, -64, 384, 7);
    }

    @Test
    void aQueryAskedAgainIsARepeatOfItsKind() {
        QueryTally tally = new QueryTally(1000);
        tally.record(height("not_air", 10, 20));
        tally.record(height("not_air", 10, 20));
        tally.record(column(11, 20));
        assertEquals("worldgen-probe: height and column queries 3, repeated 1 (33.3 %); heights 2, repeated 1 (50.0 %);"
                + " columns 1, repeated 0 (0.0 %); asked again of a column already asked, whatever the kind, 1 (33.3 %)", tally.summary());
    }

    @Test
    void anotherPredicateOrGeneratorIsAnotherQuery() {
        QueryTally tally = new QueryTally(1000);
        tally.record(height("not_air", 10, 20));
        tally.record(height("motion_blocking", 10, 20));
        tally.record(new QueryTally.Query(2, "height:not_air", 10, 20, -64, 384, 7));
        assertEquals("worldgen-probe: height and column queries 3, repeated 0 (0.0 %); heights 3, repeated 0 (0.0 %);"
                + " columns 0, repeated 0 (0.0 %); asked again of a column already asked, whatever the kind, 1 (33.3 %)", tally.summary());
    }

    @Test
    void aColumnAskedAfterAHeightOfItCountsAsAColumnAlreadyAsked() {
        QueryTally tally = new QueryTally(1000);
        tally.record(height("not_air", 10, 20));
        tally.record(column(10, 20));
        assertEquals("worldgen-probe: height and column queries 2, repeated 0 (0.0 %); heights 1, repeated 0 (0.0 %);"
                + " columns 1, repeated 0 (0.0 %); asked again of a column already asked, whatever the kind, 1 (50.0 %)", tally.summary());
    }

    @Test
    void theSummaryComesEveryIntervalOfQueries() {
        QueryTally tally = new QueryTally(2);
        assertNull(tally.record(column(1, 1)));
        assertEquals("worldgen-probe: height and column queries 2, repeated 1 (50.0 %); heights 0, repeated 0 (0.0 %);"
                + " columns 2, repeated 1 (50.0 %); asked again of a column already asked, whatever the kind, 1 (50.0 %)",
                tally.record(column(1, 1)));
    }
}
