package io.lakio.heatsink.tick;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class NoPowerTypesTest {

    /** What apoli's attribute handler does with the list of an owner's power types. */
    private static List<Object> asApolisHandlerCollects(List<Object> powerTypes) {
        return powerTypes.stream().filter(type -> true).flatMap(type -> Stream.of(type, type)).toList();
    }

    @Test
    void theHandlersPipelineEndsEmptyAsOnANewEmptyList() {
        assertEquals(asApolisHandlerCollects(new ArrayList<>()), asApolisHandlerCollects(NoPowerTypes.LIST));
        assertTrue(asApolisHandlerCollects(NoPowerTypes.LIST).isEmpty());
    }

    @Test
    void theListIsEmptyAndShared() {
        assertTrue(NoPowerTypes.LIST.isEmpty());
        assertEquals(0, NoPowerTypes.LIST.size());
        assertSame(NoPowerTypes.LIST.stream(), NoPowerTypes.LIST.stream());
    }

    // Any other use of the stream would not be the handler the patch was written against.
    @Test
    void theStreamRefusesWhatTheHandlerDoesNotAsk() {
        assertThrows(UnsupportedOperationException.class, () -> NoPowerTypes.LIST.stream().count());
        assertThrows(UnsupportedOperationException.class, () -> NoPowerTypes.LIST.stream().map(type -> type));
    }
}
