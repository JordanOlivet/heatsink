package io.lakio.heatsink.tick;

import java.lang.ref.WeakReference;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Puffish's Biome Dither looks up a block's biome by moving the block a random step in [-2, 2] on each axis,
 * then asking the game's {@code BiomeManager.getBiome}, which weighs the 8 quarts around the moved block and
 * returns one of their noise biomes. Over every step, those quarts are the 3 x 3 x 3 around the block's own
 * quart. Where they all hold one biome, that biome is the answer, whatever the random and the game's fiddle
 * would compute (Heatsink R-17); in Wildcrest about 82 % of the lookups are such.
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

    private static final Logger LOG = LoggerFactory.getLogger("Heatsink: Tick");
    private static final AtomicBoolean REPORTED = new AtomicBoolean();
    private static final Object MIXED = new Object();
    // Quart heights kept per window, from -SPAN / 2: far wider than any dimension's (the overworld's run from -16 to 79).
    private static final int SPAN = 1024;
    private static final ThreadLocal<Window> WINDOW = ThreadLocal.withInitial(Window::new);

    private DitherShortcut() {
    }

    /** The biome every quart the block's lookup can read holds, or null where they differ. */
    @SuppressWarnings("unchecked")
    public static <O, B> B knownBiome(O owner, QuartReader<O, B> reader, int x, int y, int z) {
        int quartX = x >> 2;
        int quartZ = z >> 2;
        Window window = WINDOW.get();
        if (window.owner.get() != owner) {
            window.start(owner);
            window.quartX = quartX;
            window.quartZ = quartZ;
        } else if (window.quartX != quartX || window.quartZ != quartZ) {
            window.quartX = quartX;
            window.quartZ = quartZ;
            window.clear();
        }
        int quartY = y >> 2;
        Object biome = null;
        for (int layerY = quartY - 1; layerY <= quartY + 1; layerY++) {
            Object layer = window.layer(owner, reader, layerY);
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
                B biome = reader.at(owner, x, quartY, z);
                if (biome == null) {
                    // Never seen with the game's sources: the mod's own lookup decides, as without the patch.
                    if (REPORTED.compareAndSet(false, true)) {
                        LOG.warn("a quart at {} {} {} has no noise biome: Biome Dither's lookups there are left to the mod",
                                x, quartY, z);
                    }
                    return MIXED;
                }
                if (first == null) {
                    first = biome;
                } else if (!first.equals(biome)) {
                    return MIXED;
                }
            }
        }
        return first;
    }

    /** A thread's window: its owner and quart column, and the layers read, valid while their stamp is the window's. */
    private static final class Window {
        private WeakReference<Object> owner = new WeakReference<>(null);
        private int quartX;
        private int quartZ;
        private final Object[] layers = new Object[SPAN];
        private final int[] stamps = new int[SPAN];
        private int generation = 1;

        /**
         * Another biome manager: its layers start empty, and the last one's biomes are let go. Weak: a worker
         * thread can outlive the generation region, and the world, whose manager it last read.
         */
        void start(Object manager) {
            owner = new WeakReference<>(manager);
            Arrays.fill(layers, null);
            clear();
        }

        /** Forgets every layer: a new stamp, the arrays left as they are. */
        void clear() {
            generation++;
            if (generation == 0) {
                Arrays.fill(stamps, 0);
                generation = 1;
            }
        }

        <O, B> Object layer(O owner, QuartReader<O, B> reader, int layerY) {
            int index = layerY + SPAN / 2;
            if (index < 0 || index >= SPAN) {
                return DitherShortcut.layer(owner, reader, quartX, layerY, quartZ);
            }
            if (stamps[index] != generation) {
                layers[index] = DitherShortcut.layer(owner, reader, quartX, layerY, quartZ);
                stamps[index] = generation;
            }
            return layers[index];
        }
    }
}
