package io.lakio.heatsink.render;

import java.util.Comparator;

/**
 * The order {@code Comparator.comparing(text)} gives, each element's text kept for as long as the stamp stays the same
 * object, instead of made again at each comparison. Off the thread that keeps them, each text is made again: the kept
 * texts belong to one thread (ADR-019).
 *
 * @param <T> the elements ordered
 */
public abstract class KeptTextOrder<T> implements Comparator<T> {

    private final StampedMemo<T, String> texts = new StampedMemo<>();

    @Override
    public final int compare(T first, T second) {
        return textOf(first).compareTo(textOf(second));
    }

    private String textOf(T element) {
        if (!onKeepingThread()) {
            return text(element);
        }
        String kept = texts.get(stamp(), element);
        if (kept == null) {
            kept = text(element);
            texts.put(element, kept);
        }
        return kept;
    }

    /** Whether the caller is on the thread that keeps the texts. */
    protected abstract boolean onKeepingThread();

    /** What the texts depend on besides their element: another object drops those kept. */
    protected abstract Object stamp();

    /** The element's text, made again; never null. */
    protected abstract String text(T element);
}
