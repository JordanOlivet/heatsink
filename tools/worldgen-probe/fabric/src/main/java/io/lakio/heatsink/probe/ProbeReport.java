package io.lakio.heatsink.probe;

import java.util.ArrayList;
import java.util.List;

/**
 * What one dimension's generator decorates with, in order: its possible biomes, and the placed features
 * of each decoration step. A feature's index in its step seeds its random, so two launches that list
 * them in another order decorate the same seed differently.
 */
public record ProbeReport(String dimension, List<String> biomes, List<List<String>> steps) {

    /** One line per biome and per feature, for a text diff between two launches. */
    public List<String> lines() {
        List<String> lines = new ArrayList<>();
        lines.add("dimension " + dimension);
        lines.add("biomes " + biomes.size());
        for (int index = 0; index < biomes.size(); index++) {
            lines.add("biome " + index + " " + biomes.get(index));
        }
        for (int step = 0; step < steps.size(); step++) {
            List<String> features = steps.get(step);
            lines.add("step " + step + " features " + features.size());
            for (int index = 0; index < features.size(); index++) {
                lines.add("feature " + step + " " + index + " " + features.get(index));
            }
        }
        return lines;
    }

    /** One log line: the counts, and a digest of each order, equal between two launches when the order is. */
    public String summary() {
        StringBuilder text = new StringBuilder("worldgen-probe: ").append(dimension)
                .append(": ").append(biomes.size()).append(" biomes ").append(digest(biomes));
        for (int step = 0; step < steps.size(); step++) {
            List<String> features = steps.get(step);
            text.append(", step ").append(step).append(' ').append(features.size()).append(' ').append(digest(features));
        }
        return text.toString();
    }

    static String digest(List<String> names) {
        return String.format("%08x", String.join("\n", names).hashCode());
    }
}
