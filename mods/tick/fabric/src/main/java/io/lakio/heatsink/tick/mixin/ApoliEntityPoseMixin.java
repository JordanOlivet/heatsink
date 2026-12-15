package io.lakio.heatsink.tick.mixin;

import io.lakio.heatsink.tick.ApoliModifiedPose;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * apoli asks twice per entity per tick whether a power set a pose on it ({@code PosePowerType.hasEntityPose},
 * from a mixin at the end of {@code Entity.tick}): it tests the entity against one of its interfaces, takes an
 * {@code Optional} of the pose and maps it through a lambda. The answer is whether the entity's field holds that
 * pose, read directly (Heatsink R-21; ADR-007: applied only while the method and the getter keep their shape).
 */
@Pseudo
@Mixin(targets = "io.github.apace100.apoli.power.type.PosePowerType", remap = false)
abstract class ApoliEntityPoseMixin {

    // Not required (ADR-010): the plugin checks in postApply that it landed in the method, and says so.
    @Inject(method = "hasEntityPose(Lnet/minecraft/class_1297;Lnet/minecraft/class_4050;)Z", at = @At("HEAD"), cancellable = true,
            require = 0, remap = false)
    private static void heatsink$poseFromItsField(Entity entity, Pose pose, CallbackInfoReturnable<Boolean> has) {
        int known = ApoliModifiedPose.is(entity, pose);
        if (known != ApoliModifiedPose.UNKNOWN) {
            has.setReturnValue(known == ApoliModifiedPose.YES);
        }
    }
}
