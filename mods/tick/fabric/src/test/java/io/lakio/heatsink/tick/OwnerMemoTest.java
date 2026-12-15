package io.lakio.heatsink.tick;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class OwnerMemoTest {

    /** A memo that counts its reads of each owner's table. */
    private static OwnerMemo counting(Map<Object, Map<?, ?>> tables, AtomicInteger reads) {
        return new OwnerMemo(owner -> {
            reads.incrementAndGet();
            return tables.get(owner);
        });
    }

    @Test
    void anOwnersTableIsReadOnceWhileItsReadsFollowEachOther() {
        Object owner = new Object();
        Map<Object, Map<?, ?>> tables = Map.of(owner, new HashMap<>());
        AtomicInteger reads = new AtomicInteger();
        OwnerMemo memo = counting(tables, reads);

        for (int read = 0; read < 5; read++) {
            assertSame(tables.get(owner), memo.of(owner));
        }
        assertEquals(1, reads.get());
    }

    @Test
    void anotherOwnerIsReadAndTakesThePlace() {
        Object first = new Object();
        Object second = new Object();
        Map<Object, Map<?, ?>> tables = Map.of(first, Map.of(), second, Map.of("power", "type"));
        AtomicInteger reads = new AtomicInteger();
        OwnerMemo memo = counting(tables, reads);

        assertSame(tables.get(first), memo.of(first));
        assertSame(tables.get(second), memo.of(second));
        assertSame(tables.get(first), memo.of(first));
        assertEquals(3, reads.get());
    }

    // The server and the client threads read attributes in turn, each its own entities: neither takes the other's place.
    @Test
    void eachThreadKeepsItsOwnOwner() throws InterruptedException {
        Object mine = new Object();
        Object theirs = new Object();
        Map<Object, Map<?, ?>> tables = Map.of(mine, Map.of(), theirs, Map.of("power", "type"));
        AtomicInteger reads = new AtomicInteger();
        OwnerMemo memo = counting(tables, reads);

        assertSame(tables.get(mine), memo.of(mine));
        Object[] seen = new Object[1];
        Thread other = new Thread(() -> seen[0] = memo.of(theirs));
        other.start();
        other.join();
        assertSame(tables.get(theirs), seen[0]);
        assertSame(tables.get(mine), memo.of(mine));
        assertEquals(2, reads.get());
    }

    // The table kept is the owner's own, not a copy: a power granted later shows in it.
    @Test
    void theKeptTableIsTheOwnersOwn() {
        Object owner = new Object();
        Map<Object, Object> table = new HashMap<>();
        OwnerMemo memo = new OwnerMemo(asked -> table);
        memo.of(owner);

        table.put("power", "type");
        assertEquals(1, memo.of(owner).size());
    }

    @Test
    void noOwnerHasNoTableAndIsNotRead() {
        AtomicInteger reads = new AtomicInteger();
        assertNull(counting(Map.of(), reads).of(null));
        assertEquals(0, reads.get());
    }

    // An owner without a readable table is known as such while its reads follow each other.
    @Test
    void anOwnerWithoutAReadableTableIsReadOnceToo() {
        Object owner = new Object();
        AtomicInteger reads = new AtomicInteger();
        OwnerMemo memo = counting(Map.of(), reads);

        assertNull(memo.of(owner));
        assertNull(memo.of(owner));
        assertEquals(1, reads.get());
    }
}
