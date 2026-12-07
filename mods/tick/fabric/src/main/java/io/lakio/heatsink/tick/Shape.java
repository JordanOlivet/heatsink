package io.lakio.heatsink.tick;

import java.util.ArrayList;
import java.util.List;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.LineNumberNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.util.Printer;

/**
 * The start of a method a patch relies on (ADR-007): its first instructions, as tokens, in order. A
 * patch's reasoning rests on what those instructions do (which value is read, which call made, where each
 * branch leaves), so a method fits only when it starts with exactly them; labels, line numbers and frames
 * are left out. A jump whose target goes straight to a return reads {@code IFEQ>RETURN}, so the token says
 * where the branch leaves, not only that it branches.
 *
 * @param method the method's name
 * @param descriptor the method's descriptor
 * @param start its first instructions' tokens
 */
public record Shape(String method, String descriptor, List<String> start) {

    /** Whether the method is in the class and starts with exactly these instructions. */
    public boolean fits(List<MethodNode> methods) {
        for (MethodNode candidate : methods) {
            if (candidate.name.equals(method) && candidate.desc.equals(descriptor)) {
                List<String> tokens = tokens(candidate);
                return tokens.size() >= start.size() && tokens.subList(0, start.size()).equals(start);
            }
        }
        return false;
    }

    /** The method's instructions as tokens: what {@link #start} is written in. */
    public static List<String> tokens(MethodNode method) {
        List<String> tokens = new ArrayList<>();
        for (AbstractInsnNode instruction : method.instructions) {
            if (!(instruction instanceof LabelNode || instruction instanceof LineNumberNode || instruction instanceof FrameNode)) {
                tokens.add(token(instruction));
            }
        }
        return tokens;
    }

    private static String token(AbstractInsnNode instruction) {
        String opcode = Printer.OPCODES[instruction.getOpcode()];
        if (instruction instanceof MethodInsnNode call) {
            return opcode + " " + call.owner + "." + call.name + call.desc;
        }
        if (instruction instanceof FieldInsnNode field) {
            return opcode + " " + field.owner + "." + field.name;
        }
        if (instruction instanceof InvokeDynamicInsnNode dynamic) {
            return opcode + " " + dynamic.name + dynamic.desc;
        }
        if (instruction instanceof LdcInsnNode constant) {
            return opcode + " " + (constant.cst instanceof Type type ? type.getDescriptor() : String.valueOf(constant.cst));
        }
        if (instruction instanceof VarInsnNode variable) {
            return opcode + " " + variable.var;
        }
        if (instruction instanceof TypeInsnNode type) {
            return opcode + " " + type.desc;
        }
        if (instruction instanceof JumpInsnNode jump) {
            AbstractInsnNode landing = jump.label;
            while (landing instanceof LabelNode || landing instanceof LineNumberNode || landing instanceof FrameNode) {
                landing = landing.getNext();
            }
            boolean leaves = landing != null && landing.getOpcode() >= Opcodes.IRETURN && landing.getOpcode() <= Opcodes.RETURN;
            return leaves ? opcode + ">" + Printer.OPCODES[landing.getOpcode()] : opcode;
        }
        return opcode;
    }
}
