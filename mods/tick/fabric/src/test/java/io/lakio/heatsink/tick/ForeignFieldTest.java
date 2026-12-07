package io.lakio.heatsink.tick;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class ForeignFieldTest {

    /** Stands for another mod's class: its field is set late, as a registration would. */
    public static final class Registry {
        public static String effect;
        public static Integer number = 7;
        public static Object mixed = 5;
    }

    private static final ClassLoader LOADER = ForeignFieldTest.class.getClassLoader();
    private static final String REGISTRY = Registry.class.getName();

    @Test
    void readsAFieldOnceItIsSetAndKeepsIt() {
        ForeignField<String> field = new ForeignField<>(REGISTRY, "effect", String.class);

        Registry.effect = null;
        assertNull(field.get(LOADER));
        Registry.effect = "dissolution";
        assertEquals("dissolution", field.get(LOADER));
        Registry.effect = "changed";
        assertEquals("dissolution", field.get(LOADER));
    }

    @Test
    void aMissingClassOrFieldReadsAsAbsent() {
        assertNull(new ForeignField<>("absent.mod.Registry", "effect", String.class).get(LOADER));
        assertNull(new ForeignField<>(REGISTRY, "absent", String.class).get(LOADER));
    }

    @Test
    void aFieldOfAnotherTypeReadsAsAbsent() {
        assertNull(new ForeignField<>(REGISTRY, "number", String.class).get(LOADER));
    }

    // A field that failed once is not read again: the patch needing it runs on hot paths.
    @Test
    void aFailedReadIsNotTriedAgain() {
        ForeignField<String> field = new ForeignField<>(REGISTRY, "mixed", String.class);

        Registry.mixed = 5;
        assertNull(field.get(LOADER));
        Registry.mixed = "text";
        assertNull(field.get(LOADER));
    }
}
