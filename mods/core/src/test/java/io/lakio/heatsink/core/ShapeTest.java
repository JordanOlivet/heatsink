package io.lakio.heatsink.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.LineNumberNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

class ShapeTest {

    private static final String LIVING = "net/minecraft/class_1309";
    private static final String GET_ATTRIBUTE_VALUE = "method_45325";
    private static final String HAS_EFFECT = "method_6059";

    /** A handler like Extra Spell Attributes': act when the attribute is above zero and the effect is there; with or, when either holds. */
    private static MethodNode handler(String name, String descriptor, String effectField, boolean or) {
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, name, descriptor, null, null);
        LabelNode act = new LabelNode();
        LabelNode end = new LabelNode();
        method.instructions.add(new LineNumberNode(12, new LabelNode()));
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        method.instructions.add(new FieldInsnNode(Opcodes.GETSTATIC, "mod/Init", "DISSOLUTION", "Lnet/minecraft/class_6880;"));
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, LIVING, GET_ATTRIBUTE_VALUE, "(Lnet/minecraft/class_6880;)D", false));
        method.instructions.add(new InsnNode(Opcodes.DCONST_0));
        method.instructions.add(new InsnNode(Opcodes.DCMPL));
        method.instructions.add(or ? new JumpInsnNode(Opcodes.IFGT, act) : new JumpInsnNode(Opcodes.IFLE, end));
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        method.instructions.add(new FieldInsnNode(Opcodes.GETSTATIC, "mod/Init", effectField, "Lnet/minecraft/class_6880;"));
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, LIVING, HAS_EFFECT, "(Lnet/minecraft/class_6880;)Z", false));
        method.instructions.add(new JumpInsnNode(Opcodes.IFEQ, end));
        method.instructions.add(act);
        method.instructions.add(new LdcInsnNode(Type.getObjectType("mod/Power")));
        method.instructions.add(new InsnNode(Opcodes.POP));
        method.instructions.add(end);
        method.instructions.add(new InsnNode(Opcodes.RETURN));
        return method;
    }

    private static final Shape EXPECTED = new Shape("check", "()V", List.of(
            "ALOAD 0", "GETSTATIC mod/Init.DISSOLUTION", "INVOKEVIRTUAL " + LIVING + "." + GET_ATTRIBUTE_VALUE + "(Lnet/minecraft/class_6880;)D",
            "DCONST_0", "DCMPL", "IFLE>RETURN", "ALOAD 0", "GETSTATIC mod/Init.DISSOLUTION_EFFECT",
            "INVOKEVIRTUAL " + LIVING + "." + HAS_EFFECT + "(Lnet/minecraft/class_6880;)Z", "IFEQ>RETURN"));

    @Test
    void tokensNameEachInstructionAndWhereABranchLeaves() {
        List<String> tokens = Shape.tokens(handler("check", "()V", "DISSOLUTION_EFFECT", false));

        assertEquals(EXPECTED.start(), tokens.subList(0, EXPECTED.start().size()));
        assertEquals(List.of("LDC Lmod/Power;", "POP", "RETURN"), tokens.subList(EXPECTED.start().size(), tokens.size()));
    }

    @Test
    void fitsAMethodThatStartsWithTheShape() {
        assertTrue(EXPECTED.fits(List.of(handler("check", "()V", "DISSOLUTION_EFFECT", false))));
    }

    @Test
    void doesNotFitWhenTheConditionsAreJoinedOtherwise() {
        assertFalse(EXPECTED.fits(List.of(handler("check", "()V", "DISSOLUTION_EFFECT", true))));
    }

    @Test
    void doesNotFitWhenAnotherEffectIsChecked() {
        assertFalse(EXPECTED.fits(List.of(handler("check", "()V", "OTHER_EFFECT", false))));
    }

    @Test
    void doesNotFitAnotherMethodOrDescriptor() {
        assertFalse(EXPECTED.fits(List.of(handler("renamedCheck", "()V", "DISSOLUTION_EFFECT", false))));
        assertFalse(EXPECTED.fits(List.of(handler("check", "(I)V", "DISSOLUTION_EFFECT", false))));
    }

    // FancyMenu 3.9 tests an option before the lookup a patch answers: the call is all that patch rests on.
    @Test
    void aShapeOfACallFitsWhateverStandsAroundIt() {
        Shape shape = Shape.calling("check", "()V", "INVOKEVIRTUAL " + LIVING + "." + HAS_EFFECT + "(Lnet/minecraft/class_6880;)Z");

        assertTrue(shape.fits(List.of(handler("check", "()V", "DISSOLUTIONEFFECT", false))));
        assertTrue(shape.fits(List.of(handler("check", "()V", "OTHEREFFECT", true))));
        assertFalse(shape.fits(List.of(handler("other", "()V", "DISSOLUTIONEFFECT", false))));
        assertFalse(Shape.calling("check", "()V", "INVOKEVIRTUAL " + LIVING + ".method_1()V")
                .fits(List.of(handler("check", "()V", "DISSOLUTIONEFFECT", false))));
    }
}
