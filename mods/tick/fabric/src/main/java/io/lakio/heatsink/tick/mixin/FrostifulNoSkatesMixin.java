package io.lakio.heatsink.tick.mixin;

import com.bawnorton.mixinsquared.TargetHandler;
import io.lakio.heatsink.tick.FrostifulSkates;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Frostiful's handler at the end of each living entity's {@code aiStep} reads the block under the entity's feet
 * (its supporting block, read once more for its tags), then tests whether the entity skates on it: on ice, in a
 * skating pose, with skates on. Without skates, skating is set to false and so is the walking penalty, whatever the
 * block, and the block serves nothing else. The skates are asked first: without them the position and the block are
 * not read, and the handler is handed a block that stands for any (Heatsink R-23; ADR-019: redirects, no callback;
 * Frostiful's merged method read by @Shadow). Applied after the mod's mixin (priority), only while its handler, the
 * walking penalty and the skating flag keep their shape (ADR-007).
 */
@Mixin(value = LivingEntity.class, priority = 1500)
abstract class FrostifulNoSkatesMixin {

    private static final String HANDLERS = "com.github.thedeathlycow.frostiful.mixins.entity.ice_skating.LivingEntityMovementMixin";

    // Frostiful's, merged into LivingEntity before this mixin (priority).
    @Shadow(remap = false)
    public abstract boolean frostiful$isWearingSkates();

    // Not required (ADR-008): the plugin checks in postApply that both landed in the handler, and says so.
    @TargetHandler(mixin = HANDLERS, name = "updateIsIceSkating")
    @Redirect(method = "@MixinSquared:Handler", require = 0, at = @At(value = "INVOKE", remap = false,
            target = "Lnet/minecraft/class_1309;method_23314()Lnet/minecraft/class_2338;"))
    private BlockPos heatsink$positionOnlyWithSkates(LivingEntity entity) {
        return frostiful$isWearingSkates() ? entity.getBlockPosBelowThatAffectsMyMovement() : FrostifulSkates.NOWHERE;
    }

    @TargetHandler(mixin = HANDLERS, name = "updateIsIceSkating")
    @Redirect(method = "@MixinSquared:Handler", require = 0, at = @At(value = "INVOKE", remap = false,
            target = "Lnet/minecraft/class_1937;method_8320(Lnet/minecraft/class_2338;)Lnet/minecraft/class_2680;"))
    private BlockState heatsink$blockOnlyWithSkates(Level level, BlockPos position) {
        return position == FrostifulSkates.NOWHERE ? FrostifulSkates.nowhere() : level.getBlockState(position);
    }
}
