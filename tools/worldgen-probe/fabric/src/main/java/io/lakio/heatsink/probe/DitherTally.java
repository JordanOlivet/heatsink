package io.lakio.heatsink.probe;

import java.util.Locale;
import java.util.concurrent.atomic.AtomicLong;

/**
 * How often Puffish's Biome Dither looks up a block's biome where every quart it can pick from holds one biome
 * (Heatsink R-17, step 1): there the answer is known before its random draws and the game's fiddle. The mod
 * moves the position by a draw in [-2, 2] on each axis, then the game's getBiome weighs the 8 quarts at the
 * moved position minus 2, shifted right by 2, and one more; so on each axis the candidates run from
 * {@link #lowQuart} to {@link #highQuart}. Also how often a thread's lookups follow each other in one column,
 * or in one window of quart columns, which a kept layer of quarts would serve.
 */
public final class DitherTally {

    private final AtomicLong total = new AtomicLong();
    private final AtomicLong uniform = new AtomicLong();
    private final AtomicLong sameColumn = new AtomicLong();
    private final AtomicLong sameWindow = new AtomicLong();
    private final AtomicLong checked = new AtomicLong();
    private final AtomicLong differing = new AtomicLong();
    private final ThreadLocal<long[]> previous = ThreadLocal.withInitial(() -> new long[] {Long.MIN_VALUE, Long.MIN_VALUE});

    /** The lowest quart a block coordinate's lookup can read. */
    public static int lowQuart(int coordinate) {
        return (coordinate - 4) >> 2;
    }

    /** The highest quart a block coordinate's lookup can read. */
    public static int highQuart(int coordinate) {
        return (coordinate >> 2) + 1;
    }

    /** Counts a lookup: whether its candidate quarts held one biome, and its column, on the calling thread. */
    public void record(boolean candidatesOfOneBiome, int x, int z) {
        total.incrementAndGet();
        if (candidatesOfOneBiome) {
            uniform.incrementAndGet();
        }
        long column = ((long) x << 32) | (z & 0xFFFFFFFFL);
        long window = ((long) lowQuart(x) << 32) | (lowQuart(z) & 0xFFFFFFFFL);
        long[] last = previous.get();
        if (last[0] == column) {
            sameColumn.incrementAndGet();
        }
        if (last[1] == window) {
            sameWindow.incrementAndGet();
        }
        last[0] = column;
        last[1] = window;
    }

    /** Counts a uniform lookup whose answer was compared with the biome its candidates hold. */
    public void checked(boolean same) {
        checked.incrementAndGet();
        if (!same) {
            differing.incrementAndGet();
        }
    }

    /** The counts at one moment; the workers may still add between two of them, a lookup or two at most. */
    public String summary() {
        long count = total.get();
        return String.format(Locale.ROOT, "worldgen-probe: dithered biome lookups %d, their candidate quarts of one biome %s;"
                        + " the same column as the thread's previous lookup %s, the same quart columns %s;"
                        + " uniform lookups whose answer was checked %d, answered another biome %d",
                count, part(count, uniform.get()), part(count, sameColumn.get()), part(count, sameWindow.get()),
                checked.get(), differing.get());
    }

    private static String part(long count, long part) {
        return String.format(Locale.ROOT, "%d (%.1f %%)", part, count == 0 ? 0.0 : 100.0 * part / count);
    }
}
