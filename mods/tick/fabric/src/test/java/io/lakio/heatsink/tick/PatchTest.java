package io.lakio.heatsink.tick;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

class PatchTest {

    private static final String HAS_EFFECT = "(Lnet/minecraft/class_6880;)Z";
    private static final Patch PATCH = new Patch("SomeMixin", "some_mod", "some.mod.mixin.SomeMixin", "handler", "()V",
            "net/minecraft/class_1309", "method_6059", HAS_EFFECT, "a test patch");

    private static ClassNode handlerClassWith(String handlerName, MethodInsnNode call) {
        ClassNode handlerClass = new ClassNode();
        MethodNode handler = new MethodNode(Opcodes.ACC_PUBLIC, handlerName, "()V", null, null);
        if (call != null) {
            handler.instructions.add(call);
        }
        handler.instructions.add(new InsnNode(Opcodes.RETURN));
        handlerClass.methods.add(handler);
        return handlerClass;
    }

    @Test
    void fitsAHandlerThatMakesTheCall() {
        assertTrue(PATCH.fits(handlerClassWith("handler",
                new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "net/minecraft/class_1309", "method_6059", HAS_EFFECT, false))));
    }

    @Test
    void doesNotFitAHandlerThatNoLongerMakesTheCall() {
        assertFalse(PATCH.fits(handlerClassWith("handler",
                new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "net/minecraft/class_1309", "method_6063", "()F", false))));
        assertFalse(PATCH.fits(handlerClassWith("handler", null)));
    }

    @Test
    void doesNotFitAClassWithoutTheHandler() {
        assertFalse(PATCH.fits(handlerClassWith("renamedHandler",
                new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "net/minecraft/class_1309", "method_6059", HAS_EFFECT, false))));
    }
}
