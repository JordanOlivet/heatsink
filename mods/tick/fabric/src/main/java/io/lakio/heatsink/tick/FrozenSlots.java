package io.lakio.heatsink.tick;

import it.unimi.dsi.fastutil.ints.AbstractIntSet;
import it.unimi.dsi.fastutil.ints.IntIterator;
import it.unimi.dsi.fastutil.ints.IntSet;
import java.util.Arrays;
import java.util.NoSuchElementException;

/**
 * apoli's set of every slot number, read only: the same numbers in the same order, iterated over an array
 * whose numbers are already boxed. apoli walks that set for each living entity on each tick through
 * {@code Iterator.next}, which boxes each number, and most of them lie past {@code Integer}'s small value
 * cache. The set is filled once, at its first read, and never changed after: a copy is kept, and made again
 * when apoli hands another set, or the same one with another size.
 */
public final class FrozenSlots extends AbstractIntSet {

    /** The last copy made: immutable, so one volatile read is enough for the threads that tick entities. */
    private static volatile FrozenSlots last;

    private final IntSet source;
    private final int[] values;
    private final Integer[] boxed;
    private final int[] sorted;

    private FrozenSlots(IntSet source) {
        this.source = source;
        this.values = source.toIntArray();
        this.boxed = new Integer[values.length];
        for (int index = 0; index < values.length; index++) {
            boxed[index] = values[index];
        }
        this.sorted = values.clone();
        Arrays.sort(sorted);
    }

    /** A read-only copy of apoli's set, kept while the set is the same one with the same size. */
    public static IntSet of(IntSet live) {
        FrozenSlots frozen = last;
        if (frozen == null || frozen.source != live || frozen.values.length != live.size()) {
            frozen = new FrozenSlots(live);
            last = frozen;
        }
        return frozen;
    }

    @Override
    public int size() {
        return values.length;
    }

    @Override
    public boolean contains(int key) {
        return Arrays.binarySearch(sorted, key) >= 0;
    }

    @Override
    public IntIterator iterator() {
        return new Slots();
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
