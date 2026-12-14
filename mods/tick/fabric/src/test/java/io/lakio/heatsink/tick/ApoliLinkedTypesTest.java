package io.lakio.heatsink.tick;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ApoliLinkedTypesTest {

    @Test
    void theEntityTheTypeHoldsIsAlreadyLinked() {
        Object entity = new Object();
        assertTrue(ApoliLinkedTypes.sameEntity(entity, entity));
    }

    @Test
    void anotherEntityIsNotLinked() {
        assertFalse(ApoliLinkedTypes.sameEntity(new Object(), new Object()));
    }

    @Test
    void aTypeWithoutEntityOnThisThreadIsNotLinked() {
        assertFalse(ApoliLinkedTypes.sameEntity(null, new Object()));
    }

    // apoli keeps the entity itself, read back by reference: an equal but distinct object is another entity.
    @Test
    void entitiesAreComparedByReference() {
        assertFalse(ApoliLinkedTypes.sameEntity(new String("zombie"), new String("zombie")));
    }
}
