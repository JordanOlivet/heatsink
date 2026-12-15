package io.lakio.heatsink.tick;

import net.minecraft.util.Mth;

/**
 * A hitbox's width or height as AdditionalEntityAttributes computes it: a base times three attribute values, each
 * held between a sixteenth and sixteen, an attribute the entity does not have counting for one; the product held
 * between the same bounds. The same arithmetic in the same order, so the same number to the last bit (Heatsink
 * R-21).
 */
public final class ScaledSize {

    private static final double LEAST = 0.0625;
    private static final double MOST = 16.0;

    private ScaledSize() {
    }

    /** An attribute's value as the mod reads it: one when the entity does not have the attribute. */
    public static double value(boolean present, double value) {
        return Mth.clamp(present ? value : 1.0, LEAST, MOST);
    }

    /** The size: the base times the three values, left to right. */
    public static double of(double base, double first, double scale, double second) {
        return Mth.clamp(base * first * scale * second, LEAST, MOST);
    }
}
