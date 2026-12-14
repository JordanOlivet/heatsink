package io.lakio.heatsink.tick.mixin;

import io.lakio.heatsink.tick.DitherShortcut;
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
 * Puffish's Biome Dither answers a block's biome from a random step and the game's fiddle among the quarts
 * around the block; where they all hold one biome, that biome is given at once (Heatsink R-17,
 * {@link DitherShortcut}). The mod's own method (ADR-010), named in the game's intermediary names as the mod
 * ships, applied only while it still draws its step and asks the game's getBiome (ADR-007).
 */
@Pseudo
@Mixin(targets = "net.puffish.biomedithermod.DitheringBiomeAccess", remap = false)
abstract class DitherKnownBiomeMixin {

    private static final DitherShortcut.QuartReader<BiomeManager, Holder<Biome>> NOISE_BIOME = BiomeManager::getNoiseBiomeAtQuart;

    // Not required (ADR-010): the plugin checks in postApply that it landed in the method, and says so.
    @Inject(method = "method_22393(Lnet/minecraft/class_2338;)Lnet/minecraft/class_6880;", at = @At("HEAD"), cancellable = true,
            require = 0, remap = false)
    private void heatsink$knownBiome(BlockPos pos, CallbackInfoReturnable<Holder<Biome>> biome) {
        Holder<Biome> known = DitherShortcut.knownBiome((BiomeManager) (Object) this, NOISE_BIOME, pos.getX(), pos.getY(), pos.getZ());
        if (known != null) {
            biome.setReturnValue(known);
        }
    }
}
