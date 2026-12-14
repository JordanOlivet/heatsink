package io.lakio.heatsink.probe;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class DitherTallyTest {

    /** Every quart the game's getBiome can read for a block coordinate after Biome Dither's draw in [-2, 2]. */
    private static int[] bruteForce(int coordinate) {
        int low = Integer.MAX_VALUE;
        int high = Integer.MIN_VALUE;
        for (int draw = -2; draw <= 2; draw++) {
            int base = (coordinate + draw - 2) >> 2;
            low = Math.min(low, base);
            high = Math.max(high, base + 1);
        }
        return new int[] {low, high};
    }

    @Test
    void theCandidateQuartsAreEveryOneADrawAndTheGamesCornersCanReach() {
        for (int coordinate = -70; coordinate <= 70; coordinate++) {
            int[] expected = bruteForce(coordinate);
            assertEquals(expected[0], DitherTally.lowQuart(coordinate), "low quart of " + coordinate);
            assertEquals(expected[1], DitherTally.highQuart(coordinate), "high quart of " + coordinate);
        }
    }

    @Test
    void theSummaryCountsUniformLookupsAndColumnsThatFollowEachOther() {
        DitherTally tally = new DitherTally();
        tally.record(true, 10, 20);
        tally.record(true, 10, 20);
        tally.record(false, 11, 20);
        tally.record(true, 30, 20);
        // Same column as the thread's previous lookup: the second. Same window of quart columns: the second and the third.
        tally.checked(true);
        tally.checked(false);
        assertEquals("worldgen-probe: dithered biome lookups 4, their candidate quarts of one biome 3 (75.0 %);"
                + " the same column as the thread's previous lookup 1 (25.0 %), the same quart columns 2 (50.0 %);"
                + " uniform lookups whose answer was checked 2, answered another biome 1", tally.summary());
    }
}
