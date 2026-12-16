package io.lakio.heatsink.render.mixin;

import io.lakio.heatsink.render.LevelRiverBiomes;
import io.lakio.heatsink.render.RiverMemo;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Wavify's river wave spawner walks, every ten ticks, the water columns around the player, up to some ten thousand,
 * and asks for each whether it is river water: its biome and its eight neighbours', the neighbours shared with the
 * next columns. The answers are kept by position for one walk ({@link RiverMemo}). Only this walk's test is patched:
 * Wavify's scan threads call the same test, and the memo is the render thread's. The walk's candidates, their number
 * and their order are the mod's own, which its spawn draws from (ADR-007: applied while the walk makes that call and
 * the test and the river biomes are the ones {@link RiverMemo} and {@link LevelRiverBiomes} compute).
 */
@Pseudo
@Mixin(targets = "net.superkat.wavify.wave.RiverSpawner", remap = false)
abstract class WavifyRiverMemoMixin {

    // The spawner's own, which dies with it and its level (ADR-019).
    @Unique
    private final RiverMemo heatsink$rivers = new RiverMemo();
    @Unique
    private LevelRiverBiomes heatsink$biomes;

    // Not required (ADR-010, ADR-020): the plugin checks in postApply that both landed. Once a walk, every ten ticks.
    @Inject(method = "findCandidates(Lnet/minecraft/class_746;)Ljava/util/List;", at = @At("HEAD"), require = 0)
    private void heatsink$newWalk(CallbackInfoReturnable<List<BlockPos>> walk) {
        heatsink$rivers.newWalk();
    }

    @Redirect(method = "findCandidates(Lnet/minecraft/class_746;)Ljava/util/List;", require = 0,
            at = @At(value = "INVOKE",
                    target = "Lnet/superkat/wavify/river/RiverFlow;isRiverWater(Lnet/minecraft/class_638;Lnet/minecraft/class_2338;)Z"))
    private boolean heatsink$keptRiverWater(ClientLevel level, BlockPos position) {
        // Wavify 1.5.0 passes the spawner's own level, a final field; a version that passed another gets that one's.
        if (heatsink$biomes == null || !heatsink$biomes.of(level)) {
            heatsink$biomes = new LevelRiverBiomes(level);
        }
        return heatsink$rivers.isRiverWater(position.getX(), position.getY(), position.getZ(), heatsink$biomes);
    }
}
