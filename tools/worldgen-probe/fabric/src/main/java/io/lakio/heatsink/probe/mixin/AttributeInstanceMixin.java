package io.lakio.heatsink.probe.mixin;

import io.lakio.heatsink.probe.WorldgenProbe;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Counts each attribute read, where apoli's handler and Tick's check run (R-21). */
@Mixin(AttributeInstance.class)
abstract class AttributeInstanceMixin {

    @Shadow
    @Final
    private Holder<Attribute> attribute;

    @Inject(method = "getValue", at = @At("HEAD"))
    private void heatsinkProbe$countRead(CallbackInfoReturnable<Double> value) {
        WorldgenProbe.attributeRead((AttributeInstance) (Object) this, attribute);
    }
}
