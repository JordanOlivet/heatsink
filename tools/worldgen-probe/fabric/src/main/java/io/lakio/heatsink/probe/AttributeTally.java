package io.lakio.heatsink.probe;

import java.util.Locale;
import java.util.concurrent.atomic.AtomicLong;

/**
 * How the server thread reads entity attributes, where apoli's handler (and Tick's check before it) runs on
 * each read (Heatsink R-21): how many reads a tick, whose, and what the owner's apoli powers hold. A read's
 * owner has no powers at all, has ModifyAttribute power types none of which (active or not) target the read
 * attribute, or has one that does; only the last needs apoli's own work.
 */
public final class AttributeTally {

    /** What a read's owner holds, as apoli's components say. */
    public enum Holding { NO_OWNER, NO_COMPONENT, NO_POWERS, NO_MODIFY_POWER, NONE_TARGETS, ONE_TARGETS }

    private final AtomicLong ticks = new AtomicLong();
    private final AtomicLong players = new AtomicLong();
    private final AtomicLong[] holdings = new AtomicLong[Holding.values().length];

    public AttributeTally() {
        for (int index = 0; index < holdings.length; index++) {
            holdings[index] = new AtomicLong();
        }
    }

    /** Counts one server tick. */
    public void tick() {
        ticks.incrementAndGet();
    }

    /** Counts one attribute read on the server thread. */
    public void record(boolean player, Holding holding) {
        if (player) {
            players.incrementAndGet();
        }
        holdings[holding.ordinal()].incrementAndGet();
    }

    /** The counts at one moment. */
    public String summary() {
        long reads = 0;
        for (AtomicLong count : holdings) {
            reads += count.get();
        }
        long tickCount = ticks.get();
        StringBuilder line = new StringBuilder(String.format(Locale.ROOT,
                "worldgen-probe: attribute reads on the server thread %d in %d ticks (%s a tick); by players %s",
                reads, tickCount, tickCount == 0 ? "-" : String.format(Locale.ROOT, "%.0f", (double) reads / tickCount),
                part(reads, players.get())));
        for (Holding holding : Holding.values()) {
            line.append("; ").append(holding.name().toLowerCase(Locale.ROOT).replace('_', ' ')).append(' ')
                    .append(part(reads, holdings[holding.ordinal()].get()));
        }
        return line.toString();
    }

    private static String part(long whole, long count) {
        return whole == 0 ? String.valueOf(count) : String.format(Locale.ROOT, "%d (%.1f %%)", count, 100.0 * count / whole);
    }
}
