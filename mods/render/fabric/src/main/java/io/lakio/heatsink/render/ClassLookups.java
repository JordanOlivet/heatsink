package io.lakio.heatsink.render;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * {@code Class.forName} with its answer kept, whether the class was found or not.
 *
 * <p>On Fabric the classes a game can load are fixed when it starts: a class absent once stays absent,
 * and a class found stays the same. A lookup that another mod repeats each frame or for each entity then
 * needs the class loader, and the exception of an absent class, only the first time.
 */
public final class ClassLookups {

    /**
     * Thrown for every absent class. Built once and without a stack: recording the stack is the cost of the
     * repeated lookups this class removes. The callers patched catch it and drop it, as they did the
     * original's exception.
     */
    private static final ClassNotFoundException ABSENT = new KeptAbsence();

    private static final class KeptAbsence extends ClassNotFoundException {
        private static final long serialVersionUID = 1L;

        KeptAbsence() {
            super("absent at its first lookup (answer kept by Heatsink: Render)");
        }

        @Override
        public synchronized Throwable fillInStackTrace() {
            return this;
        }
    }

    private record Key(String name, boolean initialize, ClassLoader loader) {
    }

    private static final ConcurrentMap<Key, Optional<Class<?>>> ANSWERS = new ConcurrentHashMap<>();

    private ClassLookups() {
    }

    /** The class of that name through that loader, as {@code Class.forName(name, initialize, loader)} gives it; empty when absent. */
    public static Optional<Class<?>> find(String name, boolean initialize, ClassLoader loader) {
        Key key = new Key(name, initialize, loader);
        Optional<Class<?>> known = ANSWERS.get(key);
        if (known != null) {
            return known;
        }
        // Looked up outside the map: loading a class, and initializing it, can run code that looks up
        // again, which inside computeIfAbsent's lock throws or, from another thread, can deadlock. Two
        // threads may both look up a new name once; they get the same answer.
        known = lookUp(key);
        Optional<Class<?>> first = ANSWERS.putIfAbsent(key, known);
        return first != null ? first : known;
    }

    /** {@code Class.forName(name, initialize, loader)}, answered from the kept lookups: throws the same exception for every absent class. */
    public static Class<?> forName(String name, boolean initialize, ClassLoader loader) throws ClassNotFoundException {
        Optional<Class<?>> found = find(name, initialize, loader);
        if (found.isEmpty()) {
            throw ABSENT;
        }
        return found.get();
    }

    private static Optional<Class<?>> lookUp(Key key) {
        try {
            return Optional.of(Class.forName(key.name(), key.initialize(), key.loader()));
        } catch (ClassNotFoundException absent) {
            // The answer to keep: the class is not there, and will not be for this game.
            return Optional.empty();
        }
    }
}
