package io.lakio.heatsink.render;

import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;

/**
 * Cosy Critters' hours for its moths. Its {@code Util.isDay} is computed here, the same expression on the same
 * value, since a patch never calls the mod through a compile dependency (ADR-007); the patch rests on that
 * method's shape, so a version that changes the hours leaves it out.
 */
public final class MothHours {

    /**
     * A biome holder in no tag. By day, Cosy Critters' moth spawn gets it in place of the block's biome: its
     * overworld test fails on it, and the method returns there, as the night test right after would have made it.
     */
    public static final Holder<Biome> NO_BIOME = Holder.direct(null);

    private MothHours() {
    }

    /** Cosy Critters' {@code Util.isDay}, on the level's {@code dayTime()}. */
    public static boolean isDay(long dayTime) {
        return dayTime % 24000L < 13000L;
    }
}
