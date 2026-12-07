package io.lakio.heatsink.tick.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.lakio.heatsink.tick.FrozenSlots;
import it.unimi.dsi.fastutil.ints.IntSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * apoli links each item stack of a living entity to it on every tick: {@code InventoryUtil.forEachStack}
 * walks the set of every slot number through {@code Iterator.next}, which boxes each number. It walks a
 * read-only copy of that set instead, whose numbers are boxed once (ADR-007: applied only while the method
 * starts by walking that set that way); the rest of the method stays as it is.
 */
@Pseudo
@Mixin(targets = "io.github.apace100.apoli.util.InventoryUtil", remap = false)
abstract class ApoliInventorySlotsMixin {

    // Not required (ADR-008): the plugin checks in postApply that it landed in the method, and says so.
    @ModifyExpressionValue(method = "forEachStack(Lnet/minecraft/class_1297;Ljava/util/function/Consumer;)V",
            at = @At(value = "INVOKE", target = "Lio/github/apace100/apoli/util/InventoryUtil;getAllSlots()Lit/unimi/dsi/fastutil/ints/IntSet;"),
            require = 0)
    private static IntSet heatsink$frozenSlots(IntSet slots) {
        return FrozenSlots.of(slots);
    }
}
