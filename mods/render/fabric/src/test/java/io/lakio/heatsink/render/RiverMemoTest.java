package io.lakio.heatsink.render;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

class RiverMemoTest {

    /** Rivers on a grid of columns, one height; counts how often each position is asked. */
    private static final class Grid implements RiverMemo.Biomes {
        private final boolean[][] river;
        private final Map<Long, Integer> asked = new HashMap<>();

        Grid(boolean[][] river) {
            this.river = river;
        }

        @Override
        public boolean isRiver(int x, int y, int z) {
            asked.merge(BlockPos.asLong(x, y, z), 1, Integer::sum);
            return x >= 0 && z >= 0 && x < river.length && z < river.length && river[x][z];
        }

        /** Wavify's test as it reads in its jar: the position, then its eight neighbours at the same height. */
        boolean wavify(int x, int y, int z) {
            if (isRiver(x, y, z)) {
                return true;
            }
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if ((dx != 0 || dz != 0) && isRiver(x + dx, y, z + dz)) {
                        return true;
                    }
                }
            }
            return false;
        }
    }

    private static boolean[][] randomRivers(long seed, int size) {
        Random random = new Random(seed);
        boolean[][] river = new boolean[size][size];
        for (boolean[] column : river) {
            for (int z = 0; z < size; z++) {
                column[z] = random.nextInt(12) == 0;
            }
        }
        return river;
    }

    @Test
    void eachColumnGetsWavifysAnswer() {
        for (long seed = 0; seed < 20; seed++) {
            boolean[][] rivers = randomRivers(seed, 24);
            Grid grid = new Grid(rivers);
            Grid reference = new Grid(rivers);
            RiverMemo memo = new RiverMemo();
            memo.newWalk();

            for (int x = -2; x < 26; x++) {
                for (int z = -2; z < 26; z++) {
                    assertEquals(reference.wavify(x, 63, z), memo.isRiverWater(x, 63, z, grid), "seed " + seed + " at " + x + ", " + z);
                }
            }
        }
    }

    @Test
    void aWalkAsksEachPositionOnce() {
        Grid grid = new Grid(new boolean[16][16]);
        RiverMemo memo = new RiverMemo();
        memo.newWalk();

        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                memo.isRiverWater(x, 63, z, grid);
            }
        }

        assertEquals(18 * 18, grid.asked.size());
        grid.asked.values().forEach(times -> assertEquals(1, times));
    }

    // A river can come with a chunk loaded between two walks.
    @Test
    void theNextWalkAsksAgain() {
        boolean[][] rivers = new boolean[3][3];
        Grid grid = new Grid(rivers);
        RiverMemo memo = new RiverMemo();
        memo.newWalk();
        assertEquals(false, memo.isRiverWater(1, 63, 1, grid));

        rivers[2][2] = true;
        memo.newWalk();

        assertEquals(true, memo.isRiverWater(1, 63, 1, grid));
    }

    @Test
    void heightsAreKeptApart() {
        Grid grid = new Grid(new boolean[4][4]);
        RiverMemo memo = new RiverMemo();
        memo.newWalk();

        memo.isRiverWater(1, 62, 1, grid);
        memo.isRiverWater(1, 63, 1, grid);

        assertEquals(18, grid.asked.size());
    }

    @Test
    void theKeyIsTheGamesPacking() {
        int[][] positions = {{0, 0, 0}, {-1, -64, -1}, {29_999_999, 319, -29_999_999}, {-30_000_000, -2048, 30_000_000}, {123, 2047, -456}};
        for (int[] position : positions) {
            assertEquals(BlockPos.asLong(position[0], position[1], position[2]), RiverMemo.key(position[0], position[1], position[2]));
        }
    }
}
