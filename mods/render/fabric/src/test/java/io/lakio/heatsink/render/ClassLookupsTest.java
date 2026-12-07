package io.lakio.heatsink.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import org.junit.jupiter.api.Test;

class ClassLookupsTest {

    /** Counts the lookups that reach it, for the names it is asked to watch. */
    private static final class CountingLoader extends ClassLoader {
        private final String watched;
        private int asked;

        CountingLoader(String watched) {
            super(ClassLookupsTest.class.getClassLoader());
            this.watched = watched;
        }

        @Override
        protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            if (name.equals(watched)) {
                asked++;
            }
            return super.loadClass(name, resolve);
        }
    }

    @Test
    void anAbsentClassReachesTheLoaderOnce() {
        CountingLoader loader = new CountingLoader("io.lakio.heatsink.render.Absent");

        assertTrue(ClassLookups.find("io.lakio.heatsink.render.Absent", false, loader).isEmpty());
        assertTrue(ClassLookups.find("io.lakio.heatsink.render.Absent", false, loader).isEmpty());

        assertEquals(1, loader.asked);
    }

    // A found class reaches the loader once even without the kept answers (the JVM records the classes a
    // loader was asked for), so only the class given is checked here.
    @Test
    void aFoundClassIsTheOneClassForNameGives() {
        CountingLoader loader = new CountingLoader("java.util.ArrayList");

        assertSame(ArrayList.class, ClassLookups.find("java.util.ArrayList", false, loader).orElseThrow());
        assertSame(ArrayList.class, ClassLookups.find("java.util.ArrayList", false, loader).orElseThrow());
    }

    @Test
    void eachLoaderGetsItsOwnAnswer() {
        CountingLoader first = new CountingLoader("io.lakio.heatsink.render.AlsoAbsent");
        CountingLoader second = new CountingLoader("io.lakio.heatsink.render.AlsoAbsent");

        ClassLookups.find("io.lakio.heatsink.render.AlsoAbsent", false, first);
        ClassLookups.find("io.lakio.heatsink.render.AlsoAbsent", false, second);

        assertEquals(1, first.asked);
        assertEquals(1, second.asked);
    }

    @Test
    void forNameThrowsForAnAbsentClassAndGivesAFoundOne() throws ClassNotFoundException {
        CountingLoader loader = new CountingLoader("none");

        assertThrows(ClassNotFoundException.class,
                () -> ClassLookups.forName("io.lakio.heatsink.render.StillAbsent", true, loader));
        assertSame(String.class, ClassLookups.forName("java.lang.String", true, loader));
    }
}
