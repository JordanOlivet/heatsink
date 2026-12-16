package io.lakio.heatsink.render.mixin;

import io.lakio.heatsink.render.TranslatedIdOrder;
import java.util.Comparator;
import java.util.function.Function;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Atmosfera keeps each sound's volume and subtitle setting in a sorted map, ordered by the sound's identifier
 * translated in the game's language, and translates both identifiers again at each comparison: a dozen times for
 * each of its forty sounds whose volume it reads each tick. The two maps are given the same order with the
 * translations kept until the language changes (ADR-007: applied while the class builds its maps that way).
 */
@Pseudo
@Mixin(targets = "dev.hephaestus.atmosfera.AtmosferaConfig", remap = false)
abstract class AtmosferaKeptOrderMixin {

    // Each map by its own call, which the shape of the static start places: a comparison the start makes later is
    // left as it is. Not required (ADR-010): the plugin checks in postApply that they landed, and says so.
    @Redirect(method = "<clinit>()V", require = 0,
            at = @At(value = "INVOKE", ordinal = 0,
                    target = "Ljava/util/Comparator;comparing(Ljava/util/function/Function;)Ljava/util/Comparator;"))
    private static Comparator<ResourceLocation> heatsink$keptVolumeOrder(Function<ResourceLocation, String> translated) {
        return new TranslatedIdOrder();
    }

    @Redirect(method = "<clinit>()V", require = 0,
            at = @At(value = "INVOKE", ordinal = 1,
                    target = "Ljava/util/Comparator;comparing(Ljava/util/function/Function;)Ljava/util/Comparator;"))
    private static Comparator<ResourceLocation> heatsink$keptSubtitleOrder(Function<ResourceLocation, String> translated) {
        return new TranslatedIdOrder();
    }
}
