package io.lakio.heatsink.probe;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * How often a height or column query falls in a noise cell already built on the same thread (Heatsink R-13,
 * step 1): the share a per-thread cache of the game's one-cell `NoiseChunk`s would serve, for caches of 1, 16
 * and 256 cells kept in order of use, without a bound, and on any thread. The game builds that `NoiseChunk`
 * from the cell's origin, the random state and the generator's settings clamped to the level's height, so a
 * cell is those.
 */
public final class CellTally {

    /** One cell: the generator and random state by identity, the rest by value. */
    public record Cell(int generator, int randomState, int cellX, int cellZ, int minY, int height) {
    }

    private static final int[] SIZES = {1, 16, 256};

    private final AtomicLong total = new AtomicLong();
    private final AtomicLong[] found = {new AtomicLong(), new AtomicLong(), new AtomicLong()};
    private final AtomicLong foundUnbounded = new AtomicLong();
    private final AtomicLong foundAnyThread = new AtomicLong();
    private final Set<Cell> anyThread = ConcurrentHashMap.newKeySet();
    private final ThreadLocal<ThreadCells> threads = ThreadLocal.withInitial(ThreadCells::new);

    /** Counts a query's cell, on the calling thread. */
    public void record(Cell cell) {
        ThreadCells mine = threads.get();
        for (int index = 0; index < SIZES.length; index++) {
            if (mine.recent.get(index).containsKey(cell)) {
                found[index].incrementAndGet();
            }
            mine.recent.get(index).put(cell, Boolean.TRUE);
        }
        if (!mine.all.add(cell)) {
            foundUnbounded.incrementAndGet();
        }
        if (!anyThread.add(cell)) {
            foundAnyThread.incrementAndGet();
        }
        total.incrementAndGet();
    }

    /** The counts at one moment; the workers may still add between two of them, a query or two at most. */
    public String summary() {
        long count = total.get();
        return String.format(Locale.ROOT, "worldgen-probe: cells of the queries %d, found on the same thread with a cache of 1: %s,"
                        + " of 16: %s, of 256: %s, unbounded: %s; on any thread: %s",
                count, part(count, found[0].get()), part(count, found[1].get()), part(count, found[2].get()),
                part(count, foundUnbounded.get()), part(count, foundAnyThread.get()));
    }

    private static String part(long count, long part) {
        return String.format(Locale.ROOT, "%d (%.1f %%)", part, count == 0 ? 0.0 : 100.0 * part / count);
    }

    /** A thread's cells: the recent ones for each cache size, in order of use, and every one it built. */
    private static final class ThreadCells {
        private final java.util.List<Map<Cell, Boolean>> recent = java.util.List.of(lru(SIZES[0]), lru(SIZES[1]), lru(SIZES[2]));
        private final Set<Cell> all = new HashSet<>();

        private static Map<Cell, Boolean> lru(int size) {
            return new LinkedHashMap<>(16, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<Cell, Boolean> eldest) {
                    return size() > size;
                }
            };
        }
    }
}
