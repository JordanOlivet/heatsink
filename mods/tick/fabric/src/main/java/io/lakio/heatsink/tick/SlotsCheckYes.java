package io.lakio.heatsink.tick;

import java.util.UUID;

/**
 * A yes of Accessories' slot check for one entity, as the mod's cache answered it: the cache's key is made of the
 * entity's UUID and hash, and the cache is emptied as a whole, which moves the epoch (Heatsink R-23). Immutable, so
 * a thread that reads it sees it whole.
 *
 * @param uuid the entity's UUID when the mod answered, compared by identity: the same object gives the same key
 * @param hash the entity's hash when the mod answered
 * @param atNanos when the mod answered, by {@link System#nanoTime()}
 * @param epoch the emptyings of the mod's cache counted before it answered
 */
public record SlotsCheckYes(UUID uuid, int hash, long atNanos, int epoch) {

    /**
     * How long a yes is kept. The mod's cache keeps an entry 30 s after its last read; a kept yes does not read it,
     * so the entry's expiry comes at most this much earlier than in a game without the patch.
     */
    public static final long KEPT_NANOS = 50_000_000L;

    /** Whether the mod would answer yes now: the same key, its cache not emptied since, the yes still fresh. */
    public boolean holds(UUID uuid, int hash, long nowNanos, int epoch) {
        return this.uuid == uuid && this.hash == hash && this.epoch == epoch && nowNanos - atNanos < KEPT_NANOS;
    }
}
