package io.lakio.heatsink.probe;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * How often world generation asks a generator for the same column's height or column again (Heatsink R-13):
 * the share a cache of the answers would serve. A query is what its answer depends on: the generator, the
 * kind (a heightmap's height, or the whole column), the column, the level's height range and the random state.
 */
public final class QueryTally {

    /** One query: the generator and random state by identity, the rest by value. */
    public record Query(int generator, String kind, int x, int z, int minY, int height, int randomState) {
    }

    private final long interval;
    private final AtomicLong total = new AtomicLong();
    private final Set<Query> seen = ConcurrentHashMap.newKeySet();

    /** @param interval how many queries between two summaries */
    public QueryTally(long interval) {
        this.interval = interval;
    }

    /** Counts a query; every interval queries, the summary to log, else null. */
    public String record(Query query) {
        seen.add(query);
        long count = total.incrementAndGet();
        return count % interval == 0 ? summary() : null;
    }

    public String summary() {
        long count = total.get();
        long distinct = seen.size();
        long repeated = count - distinct;
        return String.format(java.util.Locale.ROOT, "worldgen-probe: height and column queries %d, distinct %d, repeated %d (%.1f %%)",
                count, distinct, repeated, count == 0 ? 0.0 : 100.0 * repeated / count);
    }
}
