package io.lakio.heatsink.tick;

import it.unimi.dsi.fastutil.ints.AbstractIntSet;
import it.unimi.dsi.fastutil.ints.IntIterator;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import java.util.Arrays;
import java.util.NoSuchElementException;
import java.util.function.IntPredicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * apoli's set of every slot number, read only: the same numbers in the same order, iterated over an array
 * whose numbers are already boxed. apoli walks that set for each living entity on each tick through
 * {@code Iterator.next}, which boxes each number, and most of them lie past {@code Integer}'s small value
 * cache. The set is filled once, at its first read, and never changed after: a copy is kept, and made again
 * when apoli hands another set, or the same one with another size.
 */
public final class FrozenSlots extends AbstractIntSet {

    private static final Logger LOG = LoggerFactory.getLogger("Heatsink: Tick");

    /** The last copy made: immutable, so one volatile read is enough for the threads that tick entities. */
    private static volatile FrozenSlots last;

    private final IntSet source;
    private final int[] values;
    private final Integer[] boxed;
    /** The numbers {@link #keeping} kept for its last test: immutable, so a race only works them out twice. */
    private volatile Kept kept;

    private FrozenSlots(IntSet source, int[] values) {
        this.source = source;
        this.values = values;
        this.boxed = new Integer[values.length];
        for (int index = 0; index < values.length; index++) {
            boxed[index] = values[index];
        }
    }

    /**
     * A read-only copy of apoli's set, kept while the set is the same one with the same size. The set itself
     * when no faithful copy can be made: apoli fills it at its first read without a lock, and a copy taken
     * by another thread meanwhile could miss numbers yet have the final size, and then be kept for good.
     */
    public static IntSet of(IntSet live) {
        FrozenSlots frozen = last;
        if (frozen != null && frozen.source == live && frozen.values.length == live.size()) {
            return frozen;
        }
        int[] values;
        try {
            values = live.toIntArray();
        } catch (RuntimeException concurrent) {
            LOG.warn("apoli's slot set changed while it was copied: walked as it is this time", concurrent);
            return live;
        }
        if (!faithful(live, values)) {
            LOG.warn("apoli's slot set changed while it was copied ({} numbers read, {} in the set): walked as it is this time",
                    values.length, live.size());
            return live;
        }
        frozen = new FrozenSlots(live, values);
        last = frozen;
        return frozen;
    }

    /**
     * The numbers of this copy the test keeps, in the same order, worked out once for a test: the game asks one,
     * the slots of a living entity's equipment, so the last test's numbers are the ones kept.
     */
    public FrozenSlots keeping(IntPredicate test) {
        Kept known = kept;
        if (known == null || known.test != test) {
            known = new Kept(test, new FrozenSlots(source, Arrays.stream(values).filter(test).toArray()));
            kept = known;
        }
        return known.numbers;
    }

    /** Whether the copy holds each number of the set once, and nothing else. */
    static boolean faithful(IntSet live, int[] values) {
        if (values.length != live.size() || new IntOpenHashSet(values).size() != values.length) {
            return false;
        }
        for (int value : values) {
            if (!live.contains(value)) {
                return false;
            }
        }
        return true;
    }

    @Override
    public int size() {
        return values.length;
    }

    @Override
    public IntIterator iterator() {
        return new Slots();
    }

    private record Kept(IntPredicate test, FrozenSlots numbers) {
    }

    private final class Slots implements IntIterator {

        private int next;

        @Override
        public boolean hasNext() {
            return next < values.length;
        }

        @Override
        public int nextInt() {
            if (next >= values.length) {
                throw new NoSuchElementException();
            }
            return values[next++];
        }

        // The call apoli makes: Iterator.next, whose default would box the number again.
        @Override
        @Deprecated
        public Integer next() {
            if (next >= values.length) {
                throw new NoSuchElementException();
            }
            return boxed[next++];
        }
    }
}
