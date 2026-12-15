package io.lakio.heatsink.tick;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ScaledSizeTest {

    /** The clamp of the game's Mth, as its bytecode reads. */
    private static double clamp(double value, double min, double max) {
        return value < min ? min : Math.min(value, max);
    }

    /** AdditionalEntityAttributes' getScaleAttributeModifierValue, as its bytecode reads, for an entity that is there. */
    private static double asTheModReadsAValue(Double attribute) {
        double value = 1.0;
        if (attribute != null) {
            value = attribute;
        }
        return clamp(value, 0.0625, 16.0);
    }

    /** Its getHitboxWidth and getHitboxHeight, as their bytecode reads. */
    private static double asTheModSizes(double base, Double first, Double scale, Double second) {
        return clamp(base * asTheModReadsAValue(first) * asTheModReadsAValue(scale) * asTheModReadsAValue(second), 0.0625, 16.0);
    }

    private static final Double[] VALUES = {null, 1.0, 0.5, 2.0, 0.0, -3.0, 0.0625, 16.0, 40.0, 1.0E-9, 0.1, 3.3333333333333335,
        Double.NaN, Double.POSITIVE_INFINITY};

    @Test
    void aSizeIsWhatTheModComputesFromTheSameThreeValues() {
        for (double base : new double[] {1.0, 0.6, 1.95}) {
            for (Double first : VALUES) {
                for (Double scale : VALUES) {
                    for (Double second : VALUES) {
                        double expected = asTheModSizes(base, first, scale, second);
                        double sized = ScaledSize.of(base, ScaledSize.value(first != null, first == null ? 0.0 : first),
                                ScaledSize.value(scale != null, scale == null ? 0.0 : scale),
                                ScaledSize.value(second != null, second == null ? 0.0 : second));
                        assertEquals(Double.doubleToRawLongBits(expected), Double.doubleToRawLongBits(sized),
                                base + " x " + first + " x " + scale + " x " + second);
                    }
                }
            }
        }
    }
}
