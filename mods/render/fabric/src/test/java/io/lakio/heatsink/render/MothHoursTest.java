package io.lakio.heatsink.render;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import org.junit.jupiter.api.Test;

class MothHoursTest {

    // Cosy Critters' Util.isDay: dayTime() % 24000 < 13000, on a long, as its bytecode reads (LREM, LCMP).
    @Test
    void dayIsTheFirst13000TicksOfEachDay() {
        assertTrue(MothHours.isDay(0));
        assertTrue(MothHours.isDay(12_999));
        assertFalse(MothHours.isDay(13_000));
        assertFalse(MothHours.isDay(23_999));
        assertTrue(MothHours.isDay(24_000));
        assertFalse(MothHours.isDay(24_000L * 1_000_000 + 18_000));
    }

    // Java's remainder keeps the sign: a negative day time is day, as in the mod.
    @Test
    void aNegativeDayTimeIsDayAsInTheMod() {
        assertTrue(MothHours.isDay(-1));
        assertTrue(MothHours.isDay(-23_999));
    }

    @Test
    void theDayHolderIsInNoBiomeTag() {
        TagKey<Biome> overworld = TagKey.create(Registries.BIOME, ResourceLocation.withDefaultNamespace("is_overworld"));

        assertFalse(MothHours.NO_BIOME.is(overworld));
    }
}
