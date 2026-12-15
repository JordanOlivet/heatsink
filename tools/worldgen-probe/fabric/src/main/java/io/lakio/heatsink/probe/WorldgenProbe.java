package io.lakio.heatsink.probe;

import io.lakio.heatsink.probe.mixin.ChunkGeneratorAccessor;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Writes, once the server has started, each dimension's biome and placed feature order to
 * worldgen-probe/&lt;dimension&gt;.txt in the game folder, and its digests to the log (Heatsink R-16); and counts
 * the height and column queries world generation asks, logging how many repeat (R-13).
 */
public final class WorldgenProbe implements ModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("heatsink_worldgen_probe");
    private static final QueryTally QUERIES = new QueryTally(200_000);
    private static final CellTally CELLS = new CellTally();
    private static final DitherTally DITHER = new DitherTally();
    private static final AttributeTally ATTRIBUTES = new AttributeTally();

    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTED.register(WorldgenProbe::dump);
        ServerTickEvents.END_SERVER_TICK.register(server -> ATTRIBUTES.tick());
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            LOGGER.info(QUERIES.summary());
            LOGGER.info(CELLS.summary());
            LOGGER.info(DITHER.summary());
            LOGGER.info(ATTRIBUTES.summary());
        });
    }

    private static void dump(MinecraftServer server) {
        Registry<PlacedFeature> placed = server.registryAccess().registryOrThrow(Registries.PLACED_FEATURE);
        Path folder = FabricLoader.getInstance().getGameDir().resolve("worldgen-probe");
        for (ServerLevel level : server.getAllLevels()) {
            ChunkGenerator generator = level.getChunkSource().getGenerator();
            List<String> biomes = generator.getBiomeSource().possibleBiomes().stream().map(WorldgenProbe::biomeName).toList();
            List<List<String>> steps = ((ChunkGeneratorAccessor) generator).heatsinkProbe$getFeaturesPerStep().get().stream()
                    .map(step -> step.features().stream().map(feature -> featureName(placed, feature)).toList())
                    .toList();
            ProbeReport report = new ProbeReport(level.dimension().location().toString(), biomes, steps);
            Path file = folder.resolve(level.dimension().location().toString().replace(':', '_').replace('/', '_') + ".txt");
            try {
                Files.createDirectories(folder);
                Files.write(file, report.lines(), StandardCharsets.UTF_8);
            } catch (IOException exception) {
                LOGGER.error("worldgen-probe: could not write {}", file, exception);
            }
            LOGGER.info(report.summary());
        }
    }

    /** Counts a height or column query (R-13), logging the tally every 200,000 of them. */
    public static void query(QueryTally.Query query) {
        String summary = QUERIES.record(query);
        if (summary != null) {
            LOGGER.info(summary);
        }
    }

    /** Counts the cell of a height or column query (R-13, step 1). */
    public static void cell(CellTally.Cell cell) {
        CELLS.record(cell);
    }

    /** Counts one of Puffish's Biome Dither lookups (R-17, step 1). */
    public static void dither(boolean candidatesOfOneBiome, int x, int z) {
        DITHER.record(candidatesOfOneBiome, x, z);
    }

    /** Counts a uniform lookup's answer checked against its candidates' biome (R-17, step 3). */
    public static void ditherChecked(boolean same) {
        DITHER.checked(same);
    }

    /** Counts an attribute read on the server thread, and what its owner holds of apoli's powers (R-21). */
    public static void attributeRead(AttributeInstance instance, Holder<Attribute> attribute) {
        if (!"Server thread".equals(Thread.currentThread().getName())) {
            return;
        }
        Entity owner = ApoliHoldings.reachable() ? ApoliHoldings.owner(instance) : null;
        ATTRIBUTES.record(owner instanceof Player, ApoliHoldings.holding(owner, attribute));
    }

    private static String biomeName(Holder<Biome> biome) {
        return biome.unwrapKey().map(key -> key.location().toString()).orElse("<direct>");
    }

    private static String featureName(Registry<PlacedFeature> placed, PlacedFeature feature) {
        ResourceLocation id = placed.getKey(feature);
        return id == null ? "<inline>" : id.toString();
    }
}
