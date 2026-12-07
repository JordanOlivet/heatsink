package io.lakio.heatsink.tick;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

    @Test
    void anotherMethodCallingTheInjectorDoesNotCount() {
        assertFalse(HeatsinkTickMixinPlugin.handlerCallsInjector(merged("handler$hga000$some_mod$otherCheck", DESCRIPTOR, true), PATCH));
        assertFalse(HeatsinkTickMixinPlugin.handlerCallsInjector(merged("recheck", DESCRIPTOR, true), PATCH));
        assertFalse(HeatsinkTickMixinPlugin.handlerCallsInjector(merged("handler$hga000$some_mod$check", "()V", true), PATCH));
    }
}
