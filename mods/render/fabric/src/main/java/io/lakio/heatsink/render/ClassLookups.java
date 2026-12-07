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
     * Thrown for every absent class after the first lookup. Built once: creating an exception records the
     * stack, which is the cost of the repeated lookups this class removes. The callers patched catch it and
     * drop it, as they did the original.
     */
    private static final ClassNotFoundException ABSENT =
            new ClassNotFoundException("absent when the game started (answer kept by Heatsink: Render)");

    private record Key(String name, boolean initialize, ClassLoader loader) {
    }

    private static final ConcurrentMap<Key, Optional<Class<?>>> ANSWERS = new ConcurrentHashMap<>();

    private ClassLookups() {
    }

    /** The class of that name through that loader, as {@code Class.forName(name, initialize, loader)} gives it; empty when absent. */
    public static Optional<Class<?>> find(String name, boolean initialize, ClassLoader loader) {
        return ANSWERS.computeIfAbsent(new Key(name, initialize, loader), ClassLookups::lookUp);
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
