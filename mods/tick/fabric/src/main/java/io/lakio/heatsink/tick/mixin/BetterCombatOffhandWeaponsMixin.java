package io.lakio.heatsink.tick.mixin;

import com.bawnorton.mixinsquared.TargetHandler;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Better Combat's handler at the head of {@code Player.getItemBySlot} looks up the weapons of the stacks in both
 * hands, for any slot asked, and uses them only for the off hand: it hides the off hand's item while a two-handed
 * weapon is held. For any other slot the handler is handed no stack in either hand, for which the lookup answers no
 * weapon at once, and it ends as it does, its test of the slot coming after them (Heatsink R-23; ADR-019: redirects,
 * no callback, no method handle). Applied after the mod's mixin (priority), only while the handler and the lookup's
 * start keep their shape (ADR-007).
 */
@Mixin(value = Player.class, priority = 1500)
abstract class BetterCombatOffhandWeaponsMixin {

    private static final String HANDLERS = "net.bettercombat.mixin.player.PlayerEntityMixin";

    // Not required (ADR-008): the plugin checks in postApply that both landed in the handler, and says so.
    @TargetHandler(mixin = HANDLERS, name = "getEquippedStack_Pre")
    @Redirect(method = "@MixinSquared:Handler", require = 0, at = @At(value = "INVOKE", remap = false,
            target = "Lnet/minecraft/class_1661;method_7391()Lnet/minecraft/class_1799;"))
    private ItemStack heatsink$mainHandOnlyForTheOffhand(Inventory inventory, EquipmentSlot slot) {
        return slot == EquipmentSlot.OFFHAND ? inventory.getSelected() : null;
    }

    @TargetHandler(mixin = HANDLERS, name = "getEquippedStack_Pre")
    @Redirect(method = "@MixinSquared:Handler", require = 0, at = @At(value = "INVOKE", remap = false,
            target = "Lnet/minecraft/class_2371;get(I)Ljava/lang/Object;"))
    private Object heatsink$offhandOnlyForTheOffhand(NonNullList<ItemStack> hand, int index, EquipmentSlot slot) {
        return slot == EquipmentSlot.OFFHAND ? hand.get(index) : null;
    }
}
