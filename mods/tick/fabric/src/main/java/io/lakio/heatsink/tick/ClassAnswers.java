package io.lakio.heatsink.tick;

/**
 * A yes or no per class, kept where a class's identity hash points: one array read on a class met before, where
 * a {@link ClassValue} walks from the class to its map, its cache and its entry, each a cold line of memory when
 * hundreds of entities of many classes tick (Heatsink R-21). Two classes at one place push each other out: a
 * class pushed out reads as unknown, never as the other's answer, and whoever asks works it out again or keeps
 * the answers elsewhere too.
 */
public final class ClassAnswers {

    public static final int UNKNOWN = -1;
    public static final int NO = 0;
    public static final int YES = 1;

    private final Class<?>[] yes;
    private final Class<?>[] no;

    /** @param places how many classes are kept, a power of two */
    public ClassAnswers(int places) {
        if (Integer.bitCount(places) != 1) {
            throw new IllegalArgumentException(places + " is not a power of two");
        }
        this.yes = new Class<?>[places];
        this.no = new Class<?>[places];
    }

    /** The answer kept for the class: {@link #YES}, {@link #NO}, or {@link #UNKNOWN}. */
    public int known(Class<?> type) {
        int place = type.hashCode() & (yes.length - 1);
        if (yes[place] == type) {
            return YES;
        }
        return no[place] == type ? NO : UNKNOWN;
    }

    /**
     * Keeps the class's answer, which never changes. Written without a lock: a class sits in the array of its
     * own answer, so a reader that misses a write, or finds another class there, reads unknown.
     */
    public void keep(Class<?> type, boolean answer) {
        (answer ? yes : no)[type.hashCode() & (yes.length - 1)] = type;
    }
}
