package io.lakio.heatsink.tick.mixin;

import io.lakio.heatsink.tick.ApoliPowerTable;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Most of apoli's handlers ask an entity's power types of one class through the static
 * {@code PowerHolderComponent.getPowerTypes(Entity, Class, boolean)}: an {@code Optional} of the component mapped
 * through a lambda that walks the component's table, with a list made for the case without a component. For an
 * entity that holds no power the answer is the new, empty list apoli itself would return: Guava's
 * {@code newArrayList} without a component, the component's own fastutil list with an empty table (Heatsink R-21;
 * ADR-007: applied only while the method, its lambda and the component's listing keep their shape). An injector that
 * returns early, though the method is hot: its callers are dozens of handlers, none of which could be redirected alone
 * (ADR-019).
 */
@Pseudo
@Mixin(targets = "io.github.apace100.apoli.component.PowerHolderComponent", remap = false)
interface ApoliNoPowerTypesMixin {

    // Not required (ADR-010): the plugin checks in postApply that it landed in the method, and says so.
    @Inject(method = "getPowerTypes(Lnet/minecraft/class_1297;Ljava/lang/Class;Z)Ljava/util/List;", at = @At("HEAD"), cancellable = true,
            require = 0, remap = false)
    private static void heatsink$noPowerTypes(Entity entity, Class<?> type, boolean includeInactive, CallbackInfoReturnable<List<?>> types) {
        int state = ApoliPowerTable.state(entity);
        if (state == ApoliPowerTable.NO_COMPONENT) {
            types.setReturnValue(new ArrayList<>());
        } else if (state == ApoliPowerTable.NO_POWER) {
            types.setReturnValue(new ObjectArrayList<>());
        }
    }
}
