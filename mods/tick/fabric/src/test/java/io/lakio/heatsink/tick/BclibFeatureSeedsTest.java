package io.lakio.heatsink.tick;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import org.junit.jupiter.api.Test;

class BclibFeatureSeedsTest {

    private static final long SEED = 0x1234_5678_9ABC_DEF0L;
    private static final Object OVERWORLD = new Object();
    private static final Object NETHER = new Object();

    /** What BCLib 21.0.13 gives one decoration on one thread: its seed rotated by 0, 1, 2... as its features come. */
    private static List<Long> bclibAlone(long seed, int features) {
        List<Long> seeds = new ArrayList<>();
        for (int index = 0; index < features; index++) {
            seeds.add(Long.rotateRight(seed, index));
        }
        return seeds;
    }

    private static List<Long> decorate(Object generator, long seed, int features) {
        List<Long> seeds = new ArrayList<>();
        for (int index = 0; index < features; index++) {
            seeds.add(BclibFeatureSeeds.next(generator, seed));
        }
        return seeds;
    }

    @Test
    void oneDecorationGetsWhatBclibGivesOnOneThread() {
        assertEquals(bclibAlone(SEED, 5), decorate(OVERWORLD, SEED, 5));
    }

    @Test
    void theNextChunksDecorationStartsAgainFromZero() {
        decorate(OVERWORLD, SEED, 7);
        assertEquals(bclibAlone(SEED + 1, 3), decorate(OVERWORLD, SEED + 1, 3));
    }

    @Test
    void anotherDimensionsChunkWithTheSameSeedStartsAgain() {
        decorate(OVERWORLD, SEED, 7);
        assertEquals(bclibAlone(SEED, 3), decorate(NETHER, SEED, 3));
    }

    @Test
    void chunksDecoratedAtOnceOnTwoThreadsEachGetTheirOwnCount() throws Exception {
        CyclicBarrier step = new CyclicBarrier(2);
        List<List<Long>> results = new ArrayList<>(List.of(List.of(), List.of()));
        List<Thread> threads = new ArrayList<>();
        for (int which = 0; which < 2; which++) {
            int slot = which;
            long seed = SEED + which;
            threads.add(new Thread(() -> {
                List<Long> seeds = new ArrayList<>();
                try {
                    // Feature by feature in step, as two chunks decorated at once interleave.
                    for (int index = 0; index < 200; index++) {
                        step.await();
                        seeds.add(BclibFeatureSeeds.next(OVERWORLD, seed));
                    }
                } catch (Exception interrupted) {
                    throw new IllegalStateException(interrupted);
                }
                results.set(slot, seeds);
            }));
        }
        threads.forEach(Thread::start);
        for (Thread thread : threads) {
            thread.join();
        }
        assertEquals(bclibAlone(SEED, 200), results.get(0));
        assertEquals(bclibAlone(SEED + 1, 200), results.get(1));
    }
}
