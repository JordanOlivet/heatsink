package io.lakio.heatsink.tick.mixin;

import io.lakio.heatsink.tick.FrozenSlots;
import it.unimi.dsi.fastutil.ints.IntSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * apoli links each item stack of a living entity to it on every tick: {@code InventoryUtil.forEachStack}
 * walks the set of every slot number through {@code Iterator.next}, which boxes each number. It walks a
 * read-only copy of that set instead, whose numbers are boxed once (ADR-007: applied only while the method
 * starts by walking that set that way); the rest of the method stays as it is.
 */
@Pseudo
@Mixin(targets = "io.github.apace100.apoli.util.InventoryUtil", remap = false)
abstract class ApoliInventorySlotsMixin {

    @Shadow
    public static IntSet getAllSlots() {
        throw new AssertionError("apoli's InventoryUtil.getAllSlots, merged in its place");
    }

    // Not required (ADR-010): the plugin checks in postApply that it landed in the method, and says so. A
    // Mixin @Redirect, not MixinExtras' @ModifyExpressionValue, which lands only after postApply.
    @Redirect(method = "forEachStack(Lnet/minecraft/class_1297;Ljava/util/function/Consumer;)V",
            at = @At(value = "INVOKE", target = "Lio/github/apace100/apoli/util/InventoryUtil;getAllSlots()Lit/unimi/dsi/fastutil/ints/IntSet;"),
            require = 0)
    private static IntSet heatsink$frozenSlots() {
        return FrozenSlots.of(getAllSlots());
    }
}
