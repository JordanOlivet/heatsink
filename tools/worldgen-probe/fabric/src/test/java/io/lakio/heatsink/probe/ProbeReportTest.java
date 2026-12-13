package io.lakio.heatsink.probe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class ProbeReportTest {

    @Test
    void theDigestFollowsTheOrderNotOnlyTheNames() {
        assertEquals(ProbeReport.digest(List.of("a:ore", "b:tree")), ProbeReport.digest(List.of("a:ore", "b:tree")));
        assertNotEquals(ProbeReport.digest(List.of("a:ore", "b:tree")), ProbeReport.digest(List.of("b:tree", "a:ore")));
    }

    @Test
    void theLinesNumberEachBiomeAndEachFeatureOfEachStep() {
        ProbeReport report = new ProbeReport("minecraft:overworld", List.of("minecraft:plains"),
                List.of(List.of(), List.of("minecraft:ore_coal", "minecraft:trees_plains")));
        assertEquals(List.of(
                "dimension minecraft:overworld",
                "biomes 1",
                "biome 0 minecraft:plains",
                "step 0 features 0",
                "step 1 features 2",
                "feature 1 0 minecraft:ore_coal",
                "feature 1 1 minecraft:trees_plains"), report.lines());
    }

    @Test
    void theSummaryGivesEachStepItsCountAndDigest() {
        ProbeReport report = new ProbeReport("minecraft:overworld", List.of("minecraft:plains"), List.of(List.of("minecraft:ore_coal")));
        assertEquals("worldgen-probe: minecraft:overworld: 1 biomes " + ProbeReport.digest(List.of("minecraft:plains"))
                + ", step 0 1 " + ProbeReport.digest(List.of("minecraft:ore_coal")), report.summary());
    }
}
