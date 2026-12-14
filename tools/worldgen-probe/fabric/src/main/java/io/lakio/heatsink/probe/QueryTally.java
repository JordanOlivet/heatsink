package io.lakio.heatsink.probe;

import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * How often world generation asks a generator for the same column's height or column again (Heatsink R-13):
 * the share a cache of the answers would serve. A query is what its answer depends on: the generator, the
 * kind (a height by its heightmap's block predicate, which several heightmaps share, or the whole column),
 * the column, the level's height range and the random state. A column holds every height of it, so the
 * queries of a column already asked, whatever their kind, bound what a cache of columns would serve.
 */
public final class QueryTally {

    /** One query: the generator and random state by identity, the rest by value. */
    public record Query(int generator, String kind, int x, int z, int minY, int height, int randomState) {

        boolean isColumn() {
            return kind.equals("column");
        }

        Query anyKind() {
            return new Query(generator, "", x, z, minY, height, randomState);
        }
    }

    private final long interval;
    private final AtomicLong total = new AtomicLong();
    private final AtomicLong repeated = new AtomicLong();
    private final AtomicLong heights = new AtomicLong();
    private final AtomicLong heightsRepeated = new AtomicLong();
    private final AtomicLong columns = new AtomicLong();
    private final AtomicLong columnsRepeated = new AtomicLong();
    private final AtomicLong columnAlreadyAsked = new AtomicLong();
    private final Set<Query> seen = ConcurrentHashMap.newKeySet();
    private final Set<Query> seenColumns = ConcurrentHashMap.newKeySet();

    /** @param interval how many queries between two summaries */
    public QueryTally(long interval) {
        this.interval = interval;
    }

    /** Counts a query; every interval queries, the summary to log, else null. */
    public String record(Query query) {
        boolean again = !seen.add(query);
        if (again) {
            repeated.incrementAndGet();
        }
        if (query.isColumn()) {
            columns.incrementAndGet();
            if (again) {
                columnsRepeated.incrementAndGet();
            }
        } else {
            heights.incrementAndGet();
            if (again) {
                heightsRepeated.incrementAndGet();
            }
        }
        if (!seenColumns.add(query.anyKind())) {
            columnAlreadyAsked.incrementAndGet();
        }
        long count = total.incrementAndGet();
        return count % interval == 0 ? summary() : null;
    }

    /** The counts at one moment; the workers may still add between two of them, a query or two at most. */
    public String summary() {
        return String.format(Locale.ROOT, "worldgen-probe: height and column queries %s; heights %s; columns %s;"
                        + " asked again of a column already asked, whatever the kind, %s",
                share(total.get(), repeated.get()), share(heights.get(), heightsRepeated.get()),
                share(columns.get(), columnsRepeated.get()), part(total.get(), columnAlreadyAsked.get()));
    }

    private static String share(long count, long again) {
        return String.format(Locale.ROOT, "%d, repeated %s", count, part(count, again));
    }

    private static String part(long count, long part) {
        return String.format(Locale.ROOT, "%d (%.1f %%)", part, count == 0 ? 0.0 : 100.0 * part / count);
    }
}
