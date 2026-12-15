package io.lakio.heatsink.tick;

import java.util.function.Predicate;

/**
 * A yes or no per class, kept where a class's identity hash points: one array read on a class met before, where
 * a {@link ClassValue} walks from the class to its map, its cache and its entry, each a cold line of memory when
 * hundreds of entities of many classes tick (Heatsink R-21). Two classes at one place push each other out, and
 * the rule is asked again: it has to be cheap, or itself kept.
 */
public final class ClassAnswers {

    private final Predicate<Class<?>> rule;
    private final Class<?>[] yes;
    private final Class<?>[] no;

    /** @param places how many classes are kept, a power of two */
    public ClassAnswers(int places, Predicate<Class<?>> rule) {
        if (Integer.bitCount(places) != 1) {
            throw new IllegalArgumentException(places + " is not a power of two");
        }
        this.rule = rule;
        this.yes = new Class<?>[places];
        this.no = new Class<?>[places];
    }

    /** The rule's answer for the class. */
    public boolean test(Class<?> type) {
        int place = type.hashCode() & (yes.length - 1);
        if (yes[place] == type) {
            return true;
        }
        if (no[place] == type) {
            return false;
        }
        // Written without a lock: a class sits in the array of its own answer, so a reader that misses a write,
        // or finds another class there, only asks the rule again.
        boolean answer = rule.test(type);
        (answer ? yes : no)[place] = type;
        return answer;
    }
}
