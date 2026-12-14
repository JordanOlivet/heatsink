package io.lakio.heatsink.tick;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Puffish's Biome Dither looks up a block's biome by moving the block a random step in [-2, 2] on each axis,
 * then asking the game's {@code BiomeManager.getBiome}, which weighs the 8 quarts around the moved block and
 * returns one of their noise biomes. Over every step, those quarts are the 3 x 3 x 3 around the block's own
 * quart. Where they all hold one biome, that biome is the answer, whatever the random and the game's fiddle
 * would compute (Heatsink R-17); in Wildcrest 82.4 % of the lookups are such.
 *
 * <p>The surface rules ask the blocks of a column one after the other, so each thread keeps the layers of its
 * current window of 3 x 3 quart columns: a layer's quarts are read once per column, not 27 times per block. A
 * window belongs to one biome manager, which a generation region makes for itself, and to one column of quarts;
 * another of either starts a new window.
 */
public final class DitherShortcut {

    /** How a biome manager reads a quart's noise biome. */
    @FunctionalInterface
    public interface QuartReader<O, B> {
        B at(O owner, int x, int y, int z);
    }

    private static final Object MIXED = new Object();
    private static final ThreadLocal<Window> WINDOW = ThreadLocal.withInitial(Window::new);

    private DitherShortcut() {
    }

    /** The biome every quart the block's lookup can read holds, or null where they differ. */
    @SuppressWarnings("unchecked")
    public static <O, B> B knownBiome(O owner, QuartReader<O, B> reader, int x, int y, int z) {
        int quartX = x >> 2;
        int quartZ = z >> 2;
        Window window = WINDOW.get();
        if (window.owner.get() != owner || window.quartX != quartX || window.quartZ != quartZ) {
            // Weak: a worker thread can outlive the generation region whose manager it last read.
            window.owner = new WeakReference<>(owner);
            window.quartX = quartX;
            window.quartZ = quartZ;
            window.layers.clear();
        }
        int quartY = y >> 2;
        Object biome = null;
        for (int layerY = quartY - 1; layerY <= quartY + 1; layerY++) {
            Object layer = window.layers.computeIfAbsent(layerY, at -> layer(owner, reader, quartX, at, quartZ));
            if (layer == MIXED || biome != null && !biome.equals(layer)) {
                return null;
            }
            biome = layer;
        }
        return (B) biome;
    }

    /** The biome of the window's 3 x 3 quarts at one height, or MIXED where they differ. */
    private static <O, B> Object layer(O owner, QuartReader<O, B> reader, int quartX, int quartY, int quartZ) {
        B first = null;
        for (int x = quartX - 1; x <= quartX + 1; x++) {
            for (int z = quartZ - 1; z <= quartZ + 1; z++) {
                B biome = Objects.requireNonNull(reader.at(owner, x, quartY, z), "a quart without a noise biome");
                if (first == null) {
                    first = biome;
                } else if (!first.equals(biome)) {
                    return MIXED;
                }
            }
        }
        return first;
    }

    private static final class Window {
        private WeakReference<Object> owner = new WeakReference<>(null);
        private int quartX;
        private int quartZ;
        private final Map<Integer, Object> layers = new HashMap<>();
    }
}
