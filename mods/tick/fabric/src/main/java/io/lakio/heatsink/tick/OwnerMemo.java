package io.lakio.heatsink.tick;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.function.Function;

/**
 * The table of powers of the entity whose attributes a thread is reading, kept while its reads follow each other:
 * a tick reads an entity's attributes in a row, some thirty times, and each read would otherwise look its apoli
 * component up again (Heatsink R-21). Kept per thread, not on the attribute: the game shares one instance of an
 * attribute an entity never changed among all the entities of its type, on the server and the client threads.
 * The owner and its table are held weakly, so the last entity read is not kept from being collected with its
 * world; the table is the owner's own, so a power granted or revoked later shows in it.
 */
public final class OwnerMemo {

    private final Function<Object, Map<?, ?>> read;
    // Two places: the server and the client threads are the two that read attributes every tick.
    private Kept first;
    private Kept second;
    private boolean replaceFirst;

    /** @param read an owner's table of powers, or null when it has none that can be read */
    public OwnerMemo(Function<Object, Map<?, ?>> read) {
        this.read = read;
    }

    /** The owner's table, read when the calling thread's last owner was another; null without one. */
    public Map<?, ?> of(Object owner) {
        if (owner == null) {
            return null;
        }
        Thread thread = Thread.currentThread();
        Kept kept = first;
        if (kept == null || kept.thread != thread) {
            kept = second;
        }
        if (kept != null && kept.thread == thread && kept.owner.refersTo(owner)) {
            if (kept.table == null) {
                return null;
            }
            Map<?, ?> table = kept.table.get();
            if (table != null) {
                return table;
            }
        }
        Map<?, ?> table = read.apply(owner);
        keep(new Kept(thread, new WeakReference<>(owner), table == null ? null : new WeakReference<>(table)));
        return table;
    }

    /** In the calling thread's place if it has one, else in a free one, else in turn. */
    private void keep(Kept fresh) {
        Kept one = first;
        Kept two = second;
        if (one == null || one.thread == fresh.thread) {
            first = fresh;
        } else if (two == null || two.thread == fresh.thread) {
            second = fresh;
        } else if (replaceFirst) {
            replaceFirst = false;
            first = fresh;
        } else {
            replaceFirst = true;
            second = fresh;
        }
    }

    /**
     * What a thread last read: immutable, so a thread that reads a place while another writes it sees one whole
     * entry or the other, and at worst reads its own owner's table again.
     *
     * @param table null when the owner has no table that can be read
     */
    private record Kept(Thread thread, WeakReference<Object> owner, WeakReference<Map<?, ?>> table) {
    }
}
