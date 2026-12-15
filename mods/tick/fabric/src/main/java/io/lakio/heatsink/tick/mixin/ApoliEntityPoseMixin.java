package io.lakio.heatsink.tick.mixin;

import com.bawnorton.mixinsquared.TargetHandler;
import io.lakio.heatsink.tick.ApoliPose;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * At the end of each entity's tick, a client handler of apoli's, merged into {@code Entity} where the server
 * thread of a single player game runs it too, asks twice whether a power set the entity's pose
 * ({@code PosePowerType.hasEntityPose}): a test of the entity against one of apoli's interfaces, which Java 21
 * answers by walking the class's interfaces, more than a hundred on a creature of a large pack, then an Optional
 * mapped through a lambda. The entity asked is this one, and the answer is whether its field, which apoli's mixin
 * added, holds that pose: read here (ADR-019), for 0.9 % of Wildcrest's server thread (Heatsink R-21). Applied
 * after apoli's mixins (priority), only while the handler, the test and the field's getter keep their shape
 * (ADR-007).
 */
@Mixin(value = Entity.class, priority = 1500)
abstract class ApoliEntityPoseMixin {

    // apoli's EntityMixin adds the field; the patch applies only while its getter still reads it.
    @Shadow(remap = false)
    private Pose apoli$modifiedEntityPose;

    @TargetHandler(mixin = "io.github.apace100.apoli.mixin.EntityMixinClient", name = "apoli$tickPseudoVars")
    // Not required (ADR-008): the plugin checks in postApply that it landed in the handler, and says so.
    @Redirect(method = "@MixinSquared:Handler",
            at = @At(value = "INVOKE", remap = false,
                    target = "Lio/github/apace100/apoli/power/type/PosePowerType;hasEntityPose(Lnet/minecraft/class_1297;Lnet/minecraft/class_4050;)Z"),
            require = 0)
    private boolean heatsink$poseOfThisEntity(Entity entity, Pose pose) {
        return ApoliPose.holds(apoli$modifiedEntityPose, pose);
    }
}
