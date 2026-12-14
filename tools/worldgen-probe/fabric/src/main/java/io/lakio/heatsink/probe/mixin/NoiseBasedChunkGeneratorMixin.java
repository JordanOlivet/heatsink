package io.lakio.heatsink.probe.mixin;

import io.lakio.heatsink.probe.CellTally;
import io.lakio.heatsink.probe.QueryTally;
import io.lakio.heatsink.probe.WorldgenProbe;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Counts the height and column queries world generation asks a noise generator (Heatsink R-13); changes none. */
@Mixin(NoiseBasedChunkGenerator.class)
abstract class NoiseBasedChunkGeneratorMixin {

    @Inject(method = "getBaseHeight", at = @At("HEAD"))
    private void heatsinkProbe$countHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random,
                                           CallbackInfoReturnable<Integer> answer) {
        // The answer depends on the heightmap's block predicate, which several heightmaps share, not on its name.
        WorldgenProbe.query(new QueryTally.Query(System.identityHashCode(this), "height:" + System.identityHashCode(type.isOpaque()), x, z,
                level.getMinBuildHeight(), level.getHeight(), System.identityHashCode(random)));
        WorldgenProbe.cell(cell(x, z, level, random));
    }

    @Inject(method = "getBaseColumn", at = @At("HEAD"))
    private void heatsinkProbe$countColumn(int x, int z, LevelHeightAccessor level, RandomState random,
                                           CallbackInfoReturnable<NoiseColumn> answer) {
        WorldgenProbe.query(new QueryTally.Query(System.identityHashCode(this), "column", x, z,
                level.getMinBuildHeight(), level.getHeight(), System.identityHashCode(random)));
        WorldgenProbe.cell(cell(x, z, level, random));
    }

    /** The cell whose one-cell NoiseChunk iterateNoiseColumn builds for the column: its origin is the cell's. */
    private CellTally.Cell cell(int x, int z, LevelHeightAccessor level, RandomState random) {
        int width = ((NoiseBasedChunkGenerator) (Object) this).generatorSettings().value().noiseSettings().getCellWidth();
        return new CellTally.Cell(System.identityHashCode(this), System.identityHashCode(random), Math.floorDiv(x, width),
                Math.floorDiv(z, width), level.getMinBuildHeight(), level.getHeight());
    }
}
