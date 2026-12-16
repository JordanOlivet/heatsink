package io.lakio.heatsink.render.mixin;

import io.lakio.heatsink.render.MothHours;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Cosy Critters tries a moth for each block the client animates, some 1300 a tick: it looks the block's biome up,
 * tests that it is the overworld's, and only then that it is night. By day the biome is not looked up: the method
 * gets a holder in no tag, its overworld test fails, and it returns there, where the night test would have made it
 * return (ADR-007: applied only while the method starts with those tests in that order, nothing drawn or changed
 * before them, and while the mod's night test is the one {@link MothHours} computes).
 */
@Pseudo
@Mixin(targets = "pigcart.cosycritters.CosyCritters", remap = false)
abstract class CosyCrittersMothMixin {

    // Not required (ADR-010, ADR-020): the plugin checks in postApply that it landed. A @Redirect, not an @Inject that
    // cancels: no callback object on each of the calls (ADR-019).
    @Redirect(method = "trySpawnMoth(Lnet/minecraft/class_638;Lnet/minecraft/class_2338;)V", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/class_638;method_23753(Lnet/minecraft/class_2338;)Lnet/minecraft/class_6880;"))
    private static Holder<Biome> heatsink$biomeByNight(ClientLevel level, BlockPos pos) {
        return MothHours.isDay(level.dayTime()) ? MothHours.NO_BIOME : level.getBiome(pos);
    }
}
