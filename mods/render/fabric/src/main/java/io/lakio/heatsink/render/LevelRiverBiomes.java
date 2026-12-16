package io.lakio.heatsink.render;

import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBiomeTags;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;

/**
 * A client level's river biomes, as Wavify's {@code WaterBiomes.isRiver} tells them: in the game's river tag, or in
 * the Fabric convention's. Computed here, since a patch never calls the mod through a compile dependency (ADR-007);
 * the patch rests on that method's shape. A river wave spawner's, on the render thread.
 */
public final class LevelRiverBiomes implements RiverMemo.Biomes {

    private final ClientLevel level;
    private final BlockPos.MutableBlockPos position = new BlockPos.MutableBlockPos();

    public LevelRiverBiomes(ClientLevel level) {
        this.level = level;
    }

    /** Whether these are that level's biomes. */
    public boolean of(ClientLevel other) {
        return level == other;
    }

    @Override
    public boolean isRiver(int x, int y, int z) {
        Holder<Biome> biome = level.getBiome(position.set(x, y, z));
        return biome.is(BiomeTags.IS_RIVER) || biome.is(ConventionalBiomeTags.IS_RIVER);
    }
}
