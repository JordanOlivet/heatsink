package io.lakio.heatsink.tick.mixin;

import com.bawnorton.mixinsquared.TargetHandler;
import io.lakio.heatsink.tick.BclibFeatureSeeds;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * BCLib rotates the seed each feature of a decoration gets by a count kept in a field of the shared chunk
 * generator, reset at each decoration's start; the handler here answers from a count of the decorating
 * thread's current decoration instead (Heatsink R-16), so chunks decorated at once on C2ME's workers get the
 * seeds BCLib gives them one at a time. Applied after BCLib's mixin (priority), only while its handlers still
 * rotate by that count and reset it at the start (ADR-007).
 */
@Mixin(value = ChunkGenerator.class, priority = 1500)
abstract class BclibFeatureSeedMixin {

    @TargetHandler(mixin = "org.betterx.bclib.mixin.common.ChunkGeneratorMixin", name = "bclib_updateFeatureSeed")
    // Not required (ADR-008): the plugin checks in postApply that it landed in the handler, and says so.
    @Inject(method = "@MixinSquared:Handler", at = @At("HEAD"), cancellable = true, require = 0)
    private void heatsink$perThreadFeatureSeed(long seed, CallbackInfoReturnable<Long> handler) {
        handler.setReturnValue(BclibFeatureSeeds.next(this, seed));
    }
}
