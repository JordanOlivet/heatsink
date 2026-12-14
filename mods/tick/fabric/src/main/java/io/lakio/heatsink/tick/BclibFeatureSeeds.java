package io.lakio.heatsink.tick;

import java.lang.ref.WeakReference;

/**
 * BCLib's feature seed counter, kept per decorating thread. BCLib rotates the seed of each feature a
 * decoration places by a count of the features before it, reset at the decoration's start; it keeps that
 * count in a field of the dimension's one chunk generator, which C2ME's workers decorating several chunks at
 * once share, so the rotations depend on how the threads interleave and the decoration differs from one
 * launch to the next (Heatsink R-16).
 *
 * <p>Here each thread counts its current decoration, known by its generator and decoration seed: a call
 * with another of either starts a new count. A chunk is decorated once, and two chunks of one dimension do
 * not share a decoration seed (it mixes the world seed with the chunk's coordinates), so each decoration
 * gets what BCLib gives it on one thread. Two cases differ from BCLib on one thread, both rare and both the
 * same at every launch: one chunk decorated twice in a row on a thread goes on counting where BCLib starts
 * again, and a decoration within another starts the outer one again after it, where BCLib goes on.
 */
public final class BclibFeatureSeeds {

    private static final ThreadLocal<Decoration> CURRENT = ThreadLocal.withInitial(Decoration::new);

    private BclibFeatureSeeds() {
    }

    /** The seed of the next feature of the decoration this seed starts or continues on generator. */
    public static long next(Object generator, long seed) {
        Decoration decoration = CURRENT.get();
        if (decoration.seed != seed || decoration.generator.get() != generator) {
            // Weak: a worker thread can outlive the world whose generator it last decorated with.
            decoration.generator = new WeakReference<>(generator);
            decoration.seed = seed;
            decoration.count = 0;
        }
        return Long.rotateRight(seed, decoration.count++);
    }

    private static final class Decoration {
        private WeakReference<Object> generator = new WeakReference<>(null);
        private long seed;
        private int count;
    }
}
