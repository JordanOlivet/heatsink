package io.lakio.heatsink.probe.mixin;

import io.lakio.heatsink.probe.DitherTally;
import io.lakio.heatsink.probe.WorldgenProbe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Counts Puffish's Biome Dither lookups whose candidate quarts all hold one biome (Heatsink R-17, step 1);
 * changes none. Named in the game's intermediary names, as the mod ships, so the probe needs no compile
 * dependency on it; without the mod it does not apply.
 */
@Pseudo
@Mixin(targets = "net.puffish.biomedithermod.DitheringBiomeAccess", remap = false)
abstract class DitheringBiomeAccessMixin {

    @Inject(method = "method_22393(Lnet/minecraft/class_2338;)Lnet/minecraft/class_6880;", at = @At("HEAD"), require = 0, remap = false)
    private void heatsinkProbe$countDither(BlockPos pos, CallbackInfoReturnable<Holder<Biome>> answer) {
        BiomeManager.NoiseBiomeSource source = ((BiomeManagerAccessor) (Object) this).heatsinkProbe$getNoiseBiomeSource();
        Holder<Biome> first = null;
        boolean oneBiome = true;
        for (int x = DitherTally.lowQuart(pos.getX()); x <= DitherTally.highQuart(pos.getX()) && oneBiome; x++) {
            for (int y = DitherTally.lowQuart(pos.getY()); y <= DitherTally.highQuart(pos.getY()) && oneBiome; y++) {
                for (int z = DitherTally.lowQuart(pos.getZ()); z <= DitherTally.highQuart(pos.getZ()) && oneBiome; z++) {
                    Holder<Biome> biome = source.getNoiseBiome(x, y, z);
                    if (first == null) {
                        first = biome;
                    } else if (!biome.equals(first)) {
                        oneBiome = false;
                    }
                }
            }
        }
        WorldgenProbe.dither(oneBiome, pos.getX(), pos.getZ());
    }
}
