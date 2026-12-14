package io.lakio.heatsink.probe.mixin;

import net.minecraft.world.level.biome.BiomeManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The noise biomes a biome manager picks from (Heatsink R-17). */
@Mixin(BiomeManager.class)
public interface BiomeManagerAccessor {
    @Accessor("noiseBiomeSource")
    BiomeManager.NoiseBiomeSource heatsinkProbe$getNoiseBiomeSource();
}
