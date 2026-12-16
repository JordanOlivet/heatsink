package io.lakio.heatsink.tick;

import io.lakio.heatsink.core.Shape;
import java.util.List;

/**
 * Better Combat's handler at the head of {@code Player.getItemBySlot}, read whole, and the start of its weapon lookup,
 * from Better Combat 2.3.2 (Wildcrest, 2026-12-16): the handler looks up the weapons of the stacks in both hands, then
 * ends for any slot but the off hand; the lookup answers null for no stack at once.
 */
final class BetterCombatShapes {

    private static final String WEAPONS = "net/bettercombat/logic/WeaponRegistry";
    private static final String ATTRIBUTES = "net/bettercombat/api/WeaponAttributes";
    private static final String ACCESSOR = "net/bettercombat/mixin/player/PlayerEntityAccessor";

    static final Shape HANDLER = new Shape("getEquippedStack_Pre", "(Lnet/minecraft/class_1304;Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;)V", List.of(
                "ICONST_0", "ISTORE 3", "ALOAD 0", "CHECKCAST " + ACCESSOR,
                "INVOKEINTERFACE " + ACCESSOR + ".getInventory()Lnet/minecraft/class_1661;",
                "INVOKEVIRTUAL net/minecraft/class_1661.method_7391()Lnet/minecraft/class_1799;", "ASTORE 4", "ALOAD 4",
                "INVOKESTATIC " + WEAPONS + ".getAttributes(Lnet/minecraft/class_1799;)L" + ATTRIBUTES + ";", "ASTORE 5",
                "ALOAD 5", "IFNULL", "ALOAD 5", "INVOKEVIRTUAL " + ATTRIBUTES + ".isTwoHanded()Z", "IFEQ", "ICONST_1",
                "ISTORE 3", "ICONST_0", "ISTORE 6", "ALOAD 0", "CHECKCAST " + ACCESSOR,
                "INVOKEINTERFACE " + ACCESSOR + ".getInventory()Lnet/minecraft/class_1661;",
                "GETFIELD net/minecraft/class_1661.field_7544", "ICONST_0",
                "INVOKEVIRTUAL net/minecraft/class_2371.get(I)Ljava/lang/Object;", "CHECKCAST net/minecraft/class_1799",
                "ASTORE 7", "ALOAD 7",
                "INVOKESTATIC " + WEAPONS + ".getAttributes(Lnet/minecraft/class_1799;)L" + ATTRIBUTES + ";", "ASTORE 8",
                "ALOAD 8", "IFNULL", "ALOAD 8", "INVOKEVIRTUAL " + ATTRIBUTES + ".isTwoHanded()Z", "IFEQ", "ICONST_1",
                "ISTORE 6", "ALOAD 1", "GETSTATIC net/minecraft/class_1304.field_6171", "IF_ACMPNE>RETURN", "ILOAD 3", "IFNE",
                "ILOAD 6", "IFEQ>RETURN", "ALOAD 2", "GETSTATIC net/minecraft/class_1799.field_8037",
                "INVOKEVIRTUAL org/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable.setReturnValue(Ljava/lang/Object;)V",
                "ALOAD 2", "INVOKEVIRTUAL org/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable.cancel()V",
                "RETURN", "RETURN"
    ));
    /** The lookup's start: no stack, no attributes, before anything is read. */
    static final Shape NULL_LOOKUP = new Shape("getAttributes", "(Lnet/minecraft/class_1799;)L" + ATTRIBUTES + ";", List.of(
                "ALOAD 0", "IFNONNULL", "ACONST_NULL", "ARETURN"));

    private BetterCombatShapes() {
    }
}
