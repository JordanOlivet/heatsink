package io.lakio.heatsink.tick.mixin;

import com.bawnorton.mixinsquared.TargetHandler;
import io.lakio.heatsink.tick.ApoliPowers;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * apoli modifies each attribute read by its ModifyAttribute powers: it lists the owner's power types,
 * filters and flattens them with streams, and returns the value as it is when no modifier comes out. When
 * none of the power types targets this attribute, that answer is returned before the streams are built;
 * otherwise apoli's handler runs as written. Applied after apoli's mixin (priority), only while its handler
 * lists the power types that way (ADR-007).
 */
@Mixin(value = AttributeInstance.class, priority = 1500)
abstract class ApoliModifyAttributeMixin {

    @Shadow
    public abstract Holder<Attribute> getAttribute();

    @TargetHandler(mixin = "io.github.apace100.apoli.mixin.EntityAttributeInstanceMixin", name = "apoli$modifyAttribute")
    // Not required (ADR-008): the plugin checks in postApply that it landed in the handler, and says so.
    @Inject(method = "@MixinSquared:Handler", at = @At("HEAD"), cancellable = true, require = 0)
    private void heatsink$noPowerForThisAttribute(double original, CallbackInfoReturnable<Double> handler) {
        if (ApoliPowers.noneTargets((AttributeInstance) (Object) this, getAttribute())) {
            handler.setReturnValue(original);
        }
    }
}
