package io.lakio.heatsink.tick;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class OwnerTableTest {

    @Test
    void anOwnersTableIsReadOnceWhileTheOwnerStays() {
        Object owner = new Object();
        Map<Object, Object> table = new HashMap<>();
        int[] reads = {0};
        OwnerTable kept = new OwnerTable();

        for (int read = 0; read < 5; read++) {
            assertSame(table, kept.of(owner, asked -> {
                reads[0]++;
                return table;
            }));
        }
        assertEquals(1, reads[0]);
    }

    @Test
    void anotherOwnersTableIsReadAgain() {
        Object first = new Object();
        Object second = new Object();
        Map<Object, Map<?, ?>> tables = Map.of(first, Map.of(), second, Map.of("power", "type"));
        OwnerTable kept = new OwnerTable();

        assertSame(tables.get(first), kept.of(first, tables::get));
        assertSame(tables.get(second), kept.of(second, tables::get));
        assertSame(tables.get(first), kept.of(first, tables::get));
    }

    // The table itself is kept, not a copy: a power granted later shows in it.
    @Test
    void theKeptTableIsTheOwnersOwn() {
        Object owner = new Object();
        Map<Object, Object> table = new HashMap<>();
        OwnerTable kept = new OwnerTable();
        kept.of(owner, asked -> table);

        table.put("power", "type");
        assertEquals(1, kept.of(owner, asked -> Map.of()).size());
    }

    @Test
    void noOwnerHasNoTable() {
        assertNull(new OwnerTable().of(null, asked -> Map.of()));
    }

    // An owner whose table cannot be read is asked again each time: apoli's own listing answers meanwhile.
    @Test
    void anOwnerWithoutAReadableTableKeepsNone() {
        Object owner = new Object();
        OwnerTable kept = new OwnerTable();

        assertNull(kept.of(owner, asked -> null));
        assertNull(kept.of(owner, asked -> null));
    }
}
