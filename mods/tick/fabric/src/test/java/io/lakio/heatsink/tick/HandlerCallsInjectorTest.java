package io.lakio.heatsink.tick;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.lakio.heatsink.core.Patch;
import io.lakio.heatsink.core.Shape;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** The plugin says a patch applied only when the other mod's merged handler calls the patch's injector. */
class HandlerCallsInjectorTest {

    private static final String DESCRIPTOR = "(Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;)V";
    private static final Patch PATCH = new Patch("SomeMixin", "some_mod", "some.mod.mixin.SomeMixin", "check",
            List.of(new Shape("check", DESCRIPTOR, List.of())), "heatsink$guard", "a test patch");

    private static ClassNode merged(String handlerName, String descriptor, boolean callsInjector) {
        ClassNode target = new ClassNode();
        MethodNode handler = new MethodNode(Opcodes.ACC_PUBLIC, handlerName, descriptor, null, null);
        // The handler's own calls are there in every case; the injector's only when it landed.
        handler.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "net/minecraft/class_1309",
                "method_6059", "(Lnet/minecraft/class_6880;)Z", false));
        if (callsInjector) {
            handler.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "net/minecraft/class_1309",
                    "handler$zzz000$heatsink_tick$heatsink$guard", "()V", false));
        }
        handler.instructions.add(new InsnNode(Opcodes.RETURN));
        target.methods.add(handler);
        return target;
    }

    // A patch with a second injector: each lands, or not, on its own.
    @Test
    void eachInjectorOfAPatchIsLookedForByItsOwnName() {
        Patch two = PATCH.alsoInjecting("check", "heatsink$other");
        ClassNode onlyTheFirst = merged("handler$hga000$some_mod$check", DESCRIPTOR, true);

        assertTrue(HeatsinkTickMixinPlugin.lands(onlyTheFirst, two, two.landings().get(0)));
        assertFalse(HeatsinkTickMixinPlugin.lands(onlyTheFirst, two, two.landings().get(1)));
    }

    @Test
    void aMergedHandlerThatCallsTheInjectorIsPatched() {
        assertTrue(HeatsinkTickMixinPlugin.handlerCallsInjector(merged("handler$hga000$some_mod$check", DESCRIPTOR, true), PATCH));
    }

    @Test
    void aMergedHandlerWithoutTheCallIsNotPatched() {
        assertFalse(HeatsinkTickMixinPlugin.handlerCallsInjector(merged("handler$hga000$some_mod$check", DESCRIPTOR, false), PATCH));
    }

    @Test
    void theModsOwnMethodThatCallsTheInjectorIsPatched() {
        assertTrue(HeatsinkTickMixinPlugin.handlerCallsInjector(merged("check", DESCRIPTOR, true), PATCH));
        assertFalse(HeatsinkTickMixinPlugin.handlerCallsInjector(merged("check", DESCRIPTOR, false), PATCH));
    }

    // Mixin drops a handler name's own "<mod id>_" prefix when it merges it: BCLib 21.0.13's
    // bclib_updateFeatureSeed became modify$cfd000$bclib$updateFeatureSeed in Wildcrest (2026-12-14).
    @Test
    void aMergedHandlerWhoseModIdPrefixMixinDroppedIsPatched() {
        Patch prefixed = new Patch("SomeMixin", "some_mod", "some.mod.mixin.SomeMixin", "some_mod_check",
                List.of(new Shape("some_mod_check", DESCRIPTOR, List.of())), "heatsink$guard", "a test patch");
        assertTrue(HeatsinkTickMixinPlugin.handlerCallsInjector(merged("modify$cfd000$some_mod$check", DESCRIPTOR, true), prefixed));
        assertFalse(HeatsinkTickMixinPlugin.handlerCallsInjector(merged("modify$cfd000$other_mod$check", DESCRIPTOR, true), prefixed));
    }

    @Test
    void anotherMethodCallingTheInjectorDoesNotCount() {
        assertFalse(HeatsinkTickMixinPlugin.handlerCallsInjector(merged("handler$hga000$some_mod$otherCheck", DESCRIPTOR, true), PATCH));
        assertFalse(HeatsinkTickMixinPlugin.handlerCallsInjector(merged("recheck", DESCRIPTOR, true), PATCH));
        assertFalse(HeatsinkTickMixinPlugin.handlerCallsInjector(merged("handler$hga000$some_mod$check", "()V", true), PATCH));
    }
}
