package io.lakio.heatsink.tick.mixin;

import com.bawnorton.mixinsquared.TargetHandler;
import io.lakio.heatsink.tick.EsaDissolution;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Extra Spell Attributes checks, on each read of a living entity's health, whether its dissolution
 * attribute is above zero and the entity has the dissolution effect, in that order. The attribute's value
 * goes through every mod that modifies attributes (apoli's powers in Wildcrest), the effect is a map look-up
 * and almost never there. Both conditions must hold for the handler to act and neither has a side effect,
 * so ending the handler when the effect is absent gives the same health, without the attribute's cost.
 * Applied after Extra Spell Attributes' mixin (priority), only while its handler checks that effect (ADR-007).
 */
@Mixin(value = LivingEntity.class, priority = 1500)
abstract class EsaHealthDissolutionMixin {

    @TargetHandler(mixin = "com.extraspellattributes.mixin.LivingEntityMixin", name = "getHealthDissolution")
    // Not required (ADR-008): the plugin checks in postApply that it landed in the handler, and says so.
    @Inject(method = "@MixinSquared:Handler", at = @At("HEAD"), cancellable = true, require = 0)
    private void heatsink$onlyWithTheEffect(CallbackInfoReturnable<Float> health, CallbackInfo handler) {
        Holder<MobEffect> effect = EsaDissolution.effect();
        // Without the effect's holder the handler runs as written: the patch steps aside.
        if (effect != null && !((LivingEntity) (Object) this).hasEffect(effect)) {
            handler.cancel();
        }
    }
}
