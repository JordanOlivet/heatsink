package io.lakio.heatsink.tick.mixin;

import com.bawnorton.mixinsquared.TargetHandler;
import io.lakio.heatsink.tick.ApoliLinkedTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * apoli links the entity type to the entity on each {@code Entity.getType}, storing a new weak reference in a
 * thread local even when it already holds that entity: about 1.9 % of Wildcrest's server thread (Heatsink R-21).
 * Where the type already holds the entity on this thread, the type is returned as apoli's handler returns it,
 * without storing it again. Applied after apoli's mixin (priority), only while its handler links the type that
 * way (ADR-007).
 */
@Mixin(value = Entity.class, priority = 1500)
abstract class ApoliSameEntityMixin {

    @TargetHandler(mixin = "io.github.apace100.apoli.mixin.EntityMixin", name = "apoli$modifyTypeTag")
    // Not required (ADR-008): the plugin checks in postApply that it landed in the handler, and says so.
    @Inject(method = "@MixinSquared:Handler", at = @At("HEAD"), cancellable = true, require = 0)
    private void heatsink$alreadyLinked(EntityType<?> type, CallbackInfoReturnable<EntityType<?>> handler) {
        if (ApoliLinkedTypes.alreadyLinked(type, (Entity) (Object) this)) {
            handler.setReturnValue(type);
        }
    }
}
