package io.lakio.heatsink.tick;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class KeptMethodTest {

    static class Animal {
        public Object slot(int number) {
            return null;
        }
    }

    static class Cow extends Animal {
    }

    static class Calf extends Cow {
    }

    static class Horse extends Animal {
        @Override
        public Object slot(int number) {
            return "saddle";
        }
    }

    static class Foal extends Horse {
    }

    // A narrower return type: the compiler adds a bridge method, declared by this class too.
    static class Donkey extends Animal {
        @Override
        public String slot(int number) {
            return "chest";
        }
    }

    static class Boat {
        public Object slot(int number) {
            return null;
        }
    }

    @Test
    void aClassWithoutItsOwnMethodKeepsTheBases() {
        assertTrue(KeptMethod.keeps(Animal.class, Animal.class, "slot", int.class));
        assertTrue(KeptMethod.keeps(Cow.class, Animal.class, "slot", int.class));
        assertTrue(KeptMethod.keeps(Calf.class, Animal.class, "slot", int.class));
    }

    @Test
    void aClassThatOverridesItDoesNot() {
        assertFalse(KeptMethod.keeps(Horse.class, Animal.class, "slot", int.class));
        assertFalse(KeptMethod.keeps(Donkey.class, Animal.class, "slot", int.class));
    }

    @Test
    void aClassUnderOneThatOverridesItDoesNot() {
        assertFalse(KeptMethod.keeps(Foal.class, Animal.class, "slot", int.class));
    }

    @Test
    void aClassOutsideTheBaseDoesNot() {
        assertFalse(KeptMethod.keeps(Boat.class, Animal.class, "slot", int.class));
    }

    @Test
    void aMethodTheClassDoesNotHaveIsNotKept() {
        assertFalse(KeptMethod.keeps(Cow.class, Animal.class, "saddle", int.class));
    }
}
