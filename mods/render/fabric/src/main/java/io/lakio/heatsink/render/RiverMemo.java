package io.lakio.heatsink.render;

import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;

/**
 * Wavify's river test, {@code RiverFlow.isRiverWater}, with each position's answer kept for one walk of its river
 * wave spawner: a position is river water when its biome or one of its eight neighbours' at the same height is a
 * river's. Neighbouring columns share most of their neighbours, so a walk asks each biome once instead of up to nine
 * times. Biomes do not change during a walk, which runs on the render thread between two chunk updates; the next walk
 * asks them again.
 */
public final class RiverMemo {

    /** Whether the biome at a position is a river's. */
    public interface Biomes {
        boolean isRiver(int x, int y, int z);
    }

    private static final byte UNKNOWN = -1;
    private static final byte RIVER = 1;
    private static final byte OTHER = 0;

    private final Long2ByteOpenHashMap known = new Long2ByteOpenHashMap();

    public RiverMemo() {
        known.defaultReturnValue(UNKNOWN);
    }

    /** Forgets the last walk's answers. */
    public void newWalk() {
        known.clear();
    }

    /** Wavify's {@code isRiverWater}: the position first, then its neighbours, as the mod asks them. */
    public boolean isRiverWater(int x, int y, int z, Biomes biomes) {
        if (river(x, y, z, biomes)) {
            return true;
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if ((dx != 0 || dz != 0) && river(x + dx, y, z + dz, biomes)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean river(int x, int y, int z, Biomes biomes) {
        long key = key(x, y, z);
        byte answer = known.get(key);
        if (answer == UNKNOWN) {
            answer = biomes.isRiver(x, y, z) ? RIVER : OTHER;
            known.put(key, answer);
        }
        return answer == RIVER;
    }

    /** The game's packing of a block position (26 bits of x and z, 12 of y), which holds every position of a world. */
    static long key(int x, int y, int z) {
        return ((x & 0x3FFFFFFL) << 38) | ((z & 0x3FFFFFFL) << 12) | (y & 0xFFFL);
    }
}
