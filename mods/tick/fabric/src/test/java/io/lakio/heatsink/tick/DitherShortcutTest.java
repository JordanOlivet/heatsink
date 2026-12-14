package io.lakio.heatsink.tick;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DitherShortcutTest {

    /** A field of noise biomes by quart, and a count of the reads. */
    private static final class Field {
        private final int[][][] biomes;
        private final int offset;
        private int reads;

        Field(long seed, int size, int kinds) {
            Random random = new Random(seed);
            biomes = new int[size][size][size];
            offset = size / 2;
            // Blocks of 3 to 6 quarts of one biome, so both uniform and mixed neighbourhoods occur.
            for (int x = 0; x < size; x++) {
                for (int y = 0; y < size; y++) {
                    for (int z = 0; z < size; z++) {
                        biomes[x][y][z] = Math.floorMod((x / 4) * 7 + (y / 5) * 3 + (z / 6) * 5 + (random.nextInt(40) == 0 ? 1 : 0), kinds);
                    }
                }
            }
        }

        Integer at(int x, int y, int z) {
            reads++;
            return biomes[x + offset][y + offset][z + offset];
        }
    }

    private static final DitherShortcut.QuartReader<Field, Integer> READER = Field::at;

    /** The answers Biome Dither can give for a block: the game's 8 corners after every draw in [-2, 2]. */
    private static Set<Integer> everyPossibleAnswer(Field field, int x, int y, int z) {
        Set<Integer> answers = new HashSet<>();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    int baseX = (x + dx - 2) >> 2;
                    int baseY = (y + dy - 2) >> 2;
                    int baseZ = (z + dz - 2) >> 2;
                    for (int corner = 0; corner < 8; corner++) {
                        answers.add(field.biomes[baseX + (corner & 4) / 4 + field.offset][baseY + (corner & 2) / 2 + field.offset]
                                [baseZ + (corner & 1) + field.offset]);
                    }
                }
            }
        }
        return answers;
    }

    @Test
    void aBiomeIsGivenExactlyWhereEveryAnswerTheModCanGiveIsThatBiome() {
        Field field = new Field(42, 64, 6);
        int given = 0;
        for (int x = -60; x <= 60; x += 3) {
            for (int z = -60; z <= 60; z += 5) {
                for (int y = 60; y >= -60; y--) {
                    Integer known = DitherShortcut.knownBiome(field, READER, x, y, z);
                    Set<Integer> possible = everyPossibleAnswer(field, x, y, z);
                    if (possible.size() == 1) {
                        assertEquals(possible.iterator().next(), known, "at " + x + " " + y + " " + z);
                        given++;
                    } else {
                        assertEquals(null, known, "at " + x + " " + y + " " + z);
                    }
                }
            }
        }
        assertTrue(given > 0, "the field held no uniform neighbourhood");
    }

    @Test
    void aColumnReadsEachQuartOfItsWindowOnce() {
        Field field = new Field(7, 64, 1);
        for (int y = 60; y >= -60; y--) {
            DitherShortcut.knownBiome(field, READER, 9, y, 13);
        }
        // 3 x 3 quart columns, each layer read once: the window holds layers -16 to 16 for y from -60 to 60.
        assertEquals(9 * 33, field.reads);
    }

    @Test
    void aHeightPastTheKeptLayersIsReadDirectly() {
        // One quart layer of another biome, far above and far below the kept layers.
        DitherShortcut.QuartReader<Object, String> banded = (owner, x, y, z) -> Math.abs(y) == 1000 ? "peaks" : "plains";
        Object owner = new Object();
        assertEquals(null, DitherShortcut.knownBiome(owner, banded, 0, 4003, 0));
        assertEquals("plains", DitherShortcut.knownBiome(owner, banded, 0, 4012, 0));
        assertEquals(null, DitherShortcut.knownBiome(owner, banded, 0, -3997, 0));
        assertEquals("plains", DitherShortcut.knownBiome(owner, banded, 0, -3988, 0));
    }

    @Test
    void biomesAreComparedByTheirEquality() {
        // Distinct objects that are equal, as two holders of one biome may be.
        DitherShortcut.QuartReader<Object, String> copies = (owner, x, y, z) -> new String("plains");
        assertEquals("plains", DitherShortcut.knownBiome(new Object(), copies, 5, 64, 5));
    }

    @Test
    void aQuartWithoutABiomeLeavesTheLookupToTheMod() {
        DitherShortcut.QuartReader<Object, String> holed = (owner, x, y, z) -> x == 2 && y == 16 && z == 2 ? null : "plains";
        assertEquals(null, DitherShortcut.knownBiome(new Object(), holed, 9, 64, 9));
        assertEquals("plains", DitherShortcut.knownBiome(new Object(), holed, 33, 64, 33));
    }

    @Test
    void anotherManagerAtTheSamePlaceIsReadAgain() {
        Field first = new Field(1, 64, 1);
        Field second = new Field(2, 64, 2);
        DitherShortcut.knownBiome(first, READER, 0, 0, 0);
        assertEquals(everyPossibleAnswer(second, 0, 0, 0).size() == 1 ? everyPossibleAnswer(second, 0, 0, 0).iterator().next() : null,
                DitherShortcut.knownBiome(second, READER, 0, 0, 0));
        assertTrue(second.reads > 0);
    }
}
