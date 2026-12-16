package io.lakio.heatsink.render;

import java.util.HashMap;
import java.util.Map;

/**
 * Values kept by key for as long as a stamp stays the same object: another stamp drops them all. Not shared between
 * threads: its owner keeps it to one (ADR-019).
 *
 * @param <K> the key
 * @param <V> the value kept
 */
public final class StampedMemo<K, V> {

    private final Map<K, V> kept = new HashMap<>();
    private Object stamp;

    /** The value kept for the key under this stamp, or null; a stamp other than the last drops all that was kept. */
    public V get(Object currentStamp, K key) {
        if (currentStamp != stamp) {
            kept.clear();
            stamp = currentStamp;
            return null;
        }
        return kept.get(key);
    }

    /** Keeps the value under the stamp last given to {@link #get}. */
    public void put(K key, V value) {
        kept.put(key, value);
    }
}
