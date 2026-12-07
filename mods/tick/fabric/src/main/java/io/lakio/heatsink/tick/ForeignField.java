package io.lakio.heatsink.tick;

import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A public static field of another mod, read by name: Heatsink has no compile dependency on the mods it
 * patches (ADR-007). The value is kept once it is set; a field that cannot be read is reported once, and
 * read as absent from then on, so the patch that needs it steps aside and the original code runs, without
 * trying again on each call.
 */
public final class ForeignField<T> {

    private static final Logger LOG = LoggerFactory.getLogger("Heatsink: Tick");

    private final String owner;
    private final String name;
    private final Class<T> type;
    private final AtomicBoolean reported = new AtomicBoolean();
    private volatile T value;
    private volatile boolean failed;

    public ForeignField(String owner, String name, Class<T> type) {
        this.owner = owner;
        this.name = name;
        this.type = type;
    }

    /** The field's value through that loader, or null while it is not set or when it cannot be read. */
    public T get(ClassLoader loader) {
        T known = value;
        if (known != null || failed) {
            return known;
        }
        try {
            Object read = Class.forName(owner, true, loader).getField(name).get(null);
            if (read == null) {
                return null;
            }
            known = type.cast(read);
            value = known;
            return known;
        } catch (ReflectiveOperationException | ClassCastException error) {
            failed = true;
            if (reported.compareAndSet(false, true)) {
                LOG.warn("cannot read {}.{}: the patch that needs it steps aside", owner, name, error);
            }
            return null;
        }
    }
}
