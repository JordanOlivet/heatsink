package io.lakio.heatsink.tick;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unimi.dsi.fastutil.ints.IntIterator;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.function.IntPredicate;
import org.junit.jupiter.api.Test;

/** The copy of apoli's slot numbers gives what the set gives, without boxing a number twice. */
class FrozenSlotsTest {

    // Numbers like the game's slot ranges: most past Integer's cache of -128 to 127.
    private static IntSet slots() {
        return new IntOpenHashSet(new int[] {0, 8, 36, 98, 99, 100, 103, 200, 226, 300, 400, 499, 500, 503});
    }

    /** What a loop through Iterator.next sees, as apoli's forEachStack walks the set. */
    @SuppressWarnings("deprecation")
    private static List<Integer> walked(IntSet set) {
        List<Integer> seen = new ArrayList<>();
        Iterator<Integer> iterator = set.iterator();
        while (iterator.hasNext()) {
            seen.add(iterator.next());
        }
        return seen;
    }

    @Test
    void itKeepsTheNumbersAskedInTheSetsOrder() {
        IntSet live = slots();
        FrozenSlots frozen = (FrozenSlots) FrozenSlots.of(live);

        List<Integer> expected = walked(live).stream().filter(slot -> slot >= 98 && slot <= 105).toList();
        assertEquals(expected, walked(frozen.keeping(slot -> slot >= 98 && slot <= 105)));
    }

    @Test
    void itKeepsTheNumbersOnce() {
        FrozenSlots frozen = (FrozenSlots) FrozenSlots.of(slots());
        int[] asked = {0};

        IntPredicate hand = slot -> {
            asked[0]++;
            return slot == 98;
        };
        IntSet first = frozen.keeping(hand);
        IntSet second = frozen.keeping(hand);
        assertSame(first, second);
        assertEquals(frozen.size(), asked[0]);
    }

    @Test
    void anotherTestKeepsItsOwnNumbers() {
        FrozenSlots frozen = (FrozenSlots) FrozenSlots.of(slots());

        assertEquals(List.of(98), walked(frozen.keeping(slot -> slot == 98)));
        assertEquals(List.of(99), walked(frozen.keeping(slot -> slot == 99)));
    }

    @Test
    void itGivesTheSetsNumbersInTheSetsOrder() {
        IntSet live = slots();
        IntSet frozen = FrozenSlots.of(live);

        assertEquals(walked(live), walked(frozen));
        assertEquals(live.size(), frozen.size());
        IntIterator numbers = frozen.iterator();
        for (int value : live) {
            assertEquals(value, numbers.nextInt());
        }
        assertFalse(numbers.hasNext());
    }

    @Test
    void itBoxesEachNumberOnce() {
        IntSet frozen = FrozenSlots.of(slots());

        List<Integer> first = walked(frozen);
        List<Integer> second = walked(frozen);
        for (int index = 0; index < first.size(); index++) {
            assertSame(first.get(index), second.get(index), "slot " + first.get(index));
        }
    }

    @Test
    void itIsKeptWhileTheSetIsTheSame() {
        IntSet live = slots();

        assertSame(FrozenSlots.of(live), FrozenSlots.of(live));
    }

    @Test
    void itIsMadeAgainForAnotherSetOrAnotherSize() {
        IntSet live = slots();
        IntSet before = FrozenSlots.of(live);

        live.add(600);
        IntSet grown = FrozenSlots.of(live);
        assertNotSame(before, grown);
        assertTrue(grown.contains(600));
        assertEquals(walked(live), walked(grown));

        assertNotSame(grown, FrozenSlots.of(slots()));
    }

    // A copy taken while another thread fills the set: the final size, but a number missing and one twice.
    @Test
    void aCopyThatMissesNumbersIsNotKept() {
        IntSet live = new IntOpenHashSet(slots()) {
            @Override
            public int[] toIntArray() {
                int[] read = super.toIntArray();
                read[1] = read[0];
                return read;
            }
        };

        assertSame(live, FrozenSlots.of(live));
        assertFalse(FrozenSlots.faithful(live, new int[] {0, 8}));
        assertFalse(FrozenSlots.faithful(slots(), new int[] {0, 8, 36, 98, 99, 100, 103, 200, 226, 300, 400, 499, 500, 504}));
        assertTrue(FrozenSlots.faithful(slots(), slots().toIntArray()));
    }

    @Test
    void itAnswersContainsLikeTheSet() {
        IntSet live = slots();
        IntSet frozen = FrozenSlots.of(live);

        for (int key = -5; key < 700; key++) {
            assertEquals(live.contains(key), frozen.contains(key), "slot " + key);
        }
    }

    @Test
    @SuppressWarnings("deprecation")
    void itIsReadOnlyAndEndsLikeAnIterator() {
        IntSet frozen = FrozenSlots.of(slots());

        assertThrows(UnsupportedOperationException.class, () -> frozen.add(700));
        Iterator<Integer> iterator = frozen.iterator();
        while (iterator.hasNext()) {
            iterator.next();
        }
        assertThrows(NoSuchElementException.class, iterator::next);
        assertThrows(UnsupportedOperationException.class, iterator::remove);
    }
}
