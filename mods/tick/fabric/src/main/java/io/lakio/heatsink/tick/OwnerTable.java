package io.lakio.heatsink.tick;

import java.util.Map;
import java.util.function.Function;

/**
 * The table of powers of an attribute's owner, kept beside the attribute while the owner stays the same: read
 * once through apoli's component, by name, where each read of the attribute would otherwise look the component up
 * again (Heatsink R-21). The table kept is the owner's own, so a power granted or revoked later shows in it.
 */
public final class OwnerTable {

    private Object owner;
    private Map<?, ?> table;

    /** The owner's table, read through {@code read} when the owner is another than the last; null without one. */
    public Map<?, ?> of(Object owner, Function<Object, Map<?, ?>> read) {
        if (owner == null) {
            return null;
        }
        if (owner != this.owner || table == null) {
            // The table first: a reader on another thread then never pairs the new owner with the old table.
            table = read.apply(owner);
            this.owner = owner;
        }
        return table;
    }
}
