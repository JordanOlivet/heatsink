package io.lakio.heatsink.probe;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class CellTallyTest {

    private static CellTally.Cell cell(int x, int z) {
        return new CellTally.Cell(1, 7, x, z, -64, 384);
    }

    @Test
    void aCellAskedAgainIsFoundByEveryCacheThatStillHoldsIt() {
        CellTally tally = new CellTally();
        tally.record(cell(0, 0));
        tally.record(cell(0, 0));
        tally.record(cell(1, 0));
        tally.record(cell(0, 0));
        // Cache of 1: only the second query; of 16 and 256 and unbounded: the second and the fourth.
        assertEquals("worldgen-probe: cells of the queries 4, found on the same thread with a cache of 1: 1 (25.0 %),"
                + " of 16: 2 (50.0 %), of 256: 2 (50.0 %), unbounded: 2 (50.0 %); on any thread: 2 (50.0 %)", tally.summary());
    }

    @Test
    void aCacheOf16ForgetsTheSeventeenthCellBack() {
        CellTally tally = new CellTally();
        for (int x = 0; x < 17; x++) {
            tally.record(cell(x, 0));
        }
        tally.record(cell(0, 0));
        assertEquals("worldgen-probe: cells of the queries 18, found on the same thread with a cache of 1: 0 (0.0 %),"
                + " of 16: 0 (0.0 %), of 256: 1 (5.6 %), unbounded: 1 (5.6 %); on any thread: 1 (5.6 %)", tally.summary());
    }

    // In order of use, not of arrival: a cell asked again goes back to the front of a cache of 16.
    @Test
    void aCellAskedAgainStaysInTheCacheOf16() {
        CellTally tally = new CellTally();
        for (int x = 0; x < 16; x++) {
            tally.record(cell(x, 0));
        }
        tally.record(cell(0, 0));
        tally.record(cell(16, 0));
        tally.record(cell(0, 0));
        assertEquals("worldgen-probe: cells of the queries 19, found on the same thread with a cache of 1: 0 (0.0 %),"
                + " of 16: 2 (10.5 %), of 256: 2 (10.5 %), unbounded: 2 (10.5 %); on any thread: 2 (10.5 %)", tally.summary());
    }

    @Test
    void aCellBuiltOnAnotherThreadIsNotFoundOnThisOne() throws InterruptedException {
        CellTally tally = new CellTally();
        Thread other = new Thread(() -> tally.record(cell(5, 5)));
        other.start();
        other.join();
        tally.record(cell(5, 5));
        assertEquals("worldgen-probe: cells of the queries 2, found on the same thread with a cache of 1: 0 (0.0 %),"
                + " of 16: 0 (0.0 %), of 256: 0 (0.0 %), unbounded: 0 (0.0 %); on any thread: 1 (50.0 %)", tally.summary());
    }
}
