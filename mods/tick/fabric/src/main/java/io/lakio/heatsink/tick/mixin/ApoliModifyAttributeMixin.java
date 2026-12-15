package io.lakio.heatsink.tick.mixin;

import com.bawnorton.mixinsquared.TargetHandler;
import io.lakio.heatsink.tick.ApoliPowerTable;
import io.lakio.heatsink.tick.ApoliPowers;
import io.lakio.heatsink.tick.NoPowerTypes;
import io.lakio.heatsink.tick.OwnerTable;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * apoli modifies each attribute read by its ModifyAttribute powers: it lists the owner's power types, filters
 * and flattens them with streams, and returns the value as it is when no modifier comes out. The listing is
 * answered here: for an owner whose table of powers is empty, or none of whose power types targets this
 * attribute, with a shared empty list whose stream ends the handler's pipeline at once; otherwise with apoli's own
 * list. A redirect, not an injector that returns early: on 5450 reads a tick, that one's callback object and boxed
 * value cost more than the handler it skipped, and so did a method handle per read (ADR-019). Applied after
 * apoli's mixin (priority), only while its handler lists the power types that way (ADR-007).
 */
@Mixin(value = AttributeInstance.class, priority = 1500)
abstract class ApoliModifyAttributeMixin {

    @Shadow
    public abstract Holder<Attribute> getAttribute();

    // The owner strongly held: apoli's own AttributeMap holds it so, and an attribute holds its map.
    @Unique
    private final OwnerTable heatsink$ownersPowers = new OwnerTable();

    @TargetHandler(mixin = "io.github.apace100.apoli.mixin.EntityAttributeInstanceMixin", name = "apoli$modifyAttribute")
    // Not required (ADR-008): the plugin checks in postApply that it landed in the handler, and says so.
    @Redirect(method = "@MixinSquared:Handler",
            at = @At(value = "INVOKE", remap = false,
                    target = "Lio/github/apace100/apoli/component/PowerHolderComponent;getPowerTypes(Lnet/minecraft/class_1297;Ljava/lang/Class;)Ljava/util/List;"),
            require = 0)
    private List<?> heatsink$noPowerForThisAttribute(Entity owner, Class<?> type) {
        Map<?, ?> powers = heatsink$ownersPowers.of(owner, ApoliPowerTable::tableOf);
        if (powers != null && powers.isEmpty()) {
            return NoPowerTypes.LIST;
        }
        List<?> types = ApoliPowers.powerTypes(owner, type);
        return ApoliPowers.noneTargets(types, getAttribute()) ? NoPowerTypes.LIST : types;
    }
}
