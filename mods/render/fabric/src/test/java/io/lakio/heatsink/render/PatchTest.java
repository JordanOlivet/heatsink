package io.lakio.heatsink.render;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

class PatchTest {

    private static final String FOR_NAME = "(Ljava/lang/String;)Ljava/lang/Class;";
    private static final Patch PATCH = new Patch("SomeMixin", "some_mod", "check", "()Z",
            "java/lang/Class", "forName", FOR_NAME, "a test patch");

    private static ClassNode classWith(String methodName, MethodInsnNode call) {
        ClassNode target = new ClassNode();
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, methodName, "()Z", null, null);
        if (call != null) {
            method.instructions.add(call);
        }
        method.instructions.add(new InsnNode(Opcodes.ICONST_1));
        method.instructions.add(new InsnNode(Opcodes.IRETURN));
        target.methods.add(method);
        return target;
    }

    @Test
    void fitsAMethodThatMakesTheCall() {
        assertTrue(PATCH.fits(classWith("check",
                new MethodInsnNode(Opcodes.INVOKESTATIC, "java/lang/Class", "forName", FOR_NAME, false))));
    }

    @Test
    void doesNotFitAMethodThatNoLongerMakesTheCall() {
        assertFalse(PATCH.fits(classWith("check",
                new MethodInsnNode(Opcodes.INVOKESTATIC, "java/lang/Class", "forName",
                        "(Ljava/lang/String;ZLjava/lang/ClassLoader;)Ljava/lang/Class;", false))));
        assertFalse(PATCH.fits(classWith("check", null)));
    }

    @Test
    void doesNotFitAClassWithoutTheMethod() {
        assertFalse(PATCH.fits(classWith("renamedCheck",
                new MethodInsnNode(Opcodes.INVOKESTATIC, "java/lang/Class", "forName", FOR_NAME, false))));
    }
}
