package io.lakio.heatsink.tick.mixin;

import com.bawnorton.mixinsquared.TargetHandler;
import io.lakio.heatsink.tick.AeaAttributes;
import io.lakio.heatsink.tick.ScaledSize;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * AdditionalEntityAttributes sizes each living entity's hitbox on every tick, and again whenever its dimensions
 * are asked: a width and a height, each the product of three attribute values, each attribute looked up in the
 * entity's attribute map, six lookups a tick. An entity's instance of an attribute, once made, stays the same:
 * the five instances are kept on the entity, and the two sizes computed from their values with the mod's own
 * arithmetic ({@link ScaledSize}). Two redirects in each of the mod's two handlers, which Mixin merges into
 * {@code LivingEntity} (Heatsink R-21; ADR-019: fields on the entity, read directly). Applied after the mod's mixin
 * (priority), only while its handlers and its computations keep their shape (ADR-007).
 */
@Mixin(value = LivingEntity.class, priority = 1500)
abstract class AeaKeptHitboxMixin {

    private static final String HANDLERS = "de.dafuqs.additionalentityattributes.mixin.common.LivingEntityScaleMixin";
    private static final String WIDTH = "Lde/dafuqs/additionalentityattributes/Support;getHitboxWidth(Lnet/minecraft/class_1309;D)D";
    private static final String HEIGHT = "Lde/dafuqs/additionalentityattributes/Support;getHitboxHeight(Lnet/minecraft/class_1309;D)D";

    // An instance is kept once the entity has it; an attribute the entity does not have is asked again.
    @Unique
    private AttributeInstance heatsink$width;
    @Unique
    private AttributeInstance heatsink$height;
    @Unique
    private AttributeInstance heatsink$hitboxScale;
    @Unique
    private AttributeInstance heatsink$hitboxWidth;
    @Unique
    private AttributeInstance heatsink$hitboxHeight;

    @TargetHandler(mixin = HANDLERS, name = "additionalEntityAttributes$recalculateDimensions")
    // Not required (ADR-008): the plugin checks in postApply that it landed in the handler, and says so.
    @Redirect(method = "@MixinSquared:Handler", at = @At(value = "INVOKE", remap = false, target = WIDTH), require = 0)
    private double heatsink$keptHitboxWidthInTick(LivingEntity entity, double base) {
        return heatsink$widthOf(entity, base);
    }

    @TargetHandler(mixin = HANDLERS, name = "additionalEntityAttributes$recalculateDimensions")
    @Redirect(method = "@MixinSquared:Handler", at = @At(value = "INVOKE", remap = false, target = HEIGHT), require = 0)
    private double heatsink$keptHitboxHeightInTick(LivingEntity entity, double base) {
        return heatsink$heightOf(entity, base);
    }

    @TargetHandler(mixin = HANDLERS, name = "additionalEntityAttributes$modifyDimensions")
    @Redirect(method = "@MixinSquared:Handler", at = @At(value = "INVOKE", remap = false, target = WIDTH), require = 0)
    private double heatsink$keptHitboxWidthInDimensions(LivingEntity entity, double base) {
        return heatsink$widthOf(entity, base);
    }

    @TargetHandler(mixin = HANDLERS, name = "additionalEntityAttributes$modifyDimensions")
    @Redirect(method = "@MixinSquared:Handler", at = @At(value = "INVOKE", remap = false, target = HEIGHT), require = 0)
    private double heatsink$keptHitboxHeightInDimensions(LivingEntity entity, double base) {
        return heatsink$heightOf(entity, base);
    }

    @Unique
    private double heatsink$widthOf(LivingEntity entity, double base) {
        if (entity != (Object) this || !AeaAttributes.READ) {
            return AeaAttributes.ownWidth(entity, base);
        }
        // The mod's order: the entity's width, the hitbox's scale, the hitbox's width.
        double width = heatsink$value(heatsink$width == null ? heatsink$width = entity.getAttribute(AeaAttributes.WIDTH) : heatsink$width);
        double scale = heatsink$value(heatsink$hitboxScale == null
                ? heatsink$hitboxScale = entity.getAttribute(AeaAttributes.HITBOX_SCALE) : heatsink$hitboxScale);
        double hitbox = heatsink$value(heatsink$hitboxWidth == null
                ? heatsink$hitboxWidth = entity.getAttribute(AeaAttributes.HITBOX_WIDTH) : heatsink$hitboxWidth);
        double kept = ScaledSize.of(base, width, scale, hitbox);
        if (AeaAttributes.VERIFY) {
            AeaAttributes.compare("width", kept, AeaAttributes.ownWidth(entity, base));
        }
        return kept;
    }

    @Unique
    private double heatsink$heightOf(LivingEntity entity, double base) {
        if (entity != (Object) this || !AeaAttributes.READ) {
            return AeaAttributes.ownHeight(entity, base);
        }
        double height = heatsink$value(heatsink$height == null ? heatsink$height = entity.getAttribute(AeaAttributes.HEIGHT) : heatsink$height);
        double scale = heatsink$value(heatsink$hitboxScale == null
                ? heatsink$hitboxScale = entity.getAttribute(AeaAttributes.HITBOX_SCALE) : heatsink$hitboxScale);
        double hitbox = heatsink$value(heatsink$hitboxHeight == null
                ? heatsink$hitboxHeight = entity.getAttribute(AeaAttributes.HITBOX_HEIGHT) : heatsink$hitboxHeight);
        double kept = ScaledSize.of(base, height, scale, hitbox);
        if (AeaAttributes.VERIFY) {
            AeaAttributes.compare("height", kept, AeaAttributes.ownHeight(entity, base));
        }
        return kept;
    }

    @Unique
    private static double heatsink$value(AttributeInstance instance) {
        return ScaledSize.value(instance != null, instance == null ? 0.0 : instance.getValue());
    }
}
