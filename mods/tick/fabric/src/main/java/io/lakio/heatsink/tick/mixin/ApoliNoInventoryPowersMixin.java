package io.lakio.heatsink.tick.mixin;

import io.lakio.heatsink.tick.ApoliPowerTable;
import java.util.function.Consumer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * After the entity's own slots, apoli's {@code InventoryUtil.forEachStack} lists the entity's inventory power
 * types through a stream pipeline, then walks their stacks, and returns. For an entity that holds no power the
 * list is empty and nothing else happens: the method returns before the pipeline is built (Heatsink R-21;
 * ADR-007: applied only while the method ends that way).
 */
@Pseudo
@Mixin(targets = "io.github.apace100.apoli.util.InventoryUtil", remap = false)
abstract class ApoliNoInventoryPowersMixin {

    // Not required (ADR-010): the plugin checks in postApply that it landed in the method, and says so.
    @Inject(method = "forEachStack(Lnet/minecraft/class_1297;Ljava/util/function/Consumer;)V",
            at = @At(value = "INVOKE",
                    target = "Lio/github/apace100/apoli/component/PowerHolderComponent;getOptional(Lnet/minecraft/class_1297;)Ljava/util/Optional;"),
            cancellable = true, require = 0)
    private static void heatsink$noInventoryPower(Entity entity, Consumer<ItemStack> action, CallbackInfo method) {
        if (ApoliPowerTable.holdsNoPower(entity)) {
            method.cancel();
        }
    }
}
