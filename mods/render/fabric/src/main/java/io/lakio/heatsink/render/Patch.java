package io.lakio.heatsink.render;

import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * One patch of another mod (ADR-007): the mixin that makes it, the mod it targets, and the shape of the
 * code it was written against, a method that makes a given call. The mixin plugin applies a patch only
 * when the targeted mod is loaded and its code still has that shape, whatever the mod's version.
 *
 * @param mixin the mixin's simple class name, as the mixin configuration lists it
 * @param modId the targeted mod's id
 * @param method the name of the targeted method
 * @param methodDescriptor the targeted method's descriptor
 * @param callOwner the internal name of the class the patched call goes to
 * @param callName the name of the patched call
 * @param callDescriptor the patched call's descriptor
 * @param what what the patch does, for the log
 */
public record Patch(String mixin, String modId, String method, String methodDescriptor, String callOwner,
                    String callName, String callDescriptor, String what) {

    /** Whether the class holds the method, and the method makes the call. */
    public boolean fits(ClassNode target) {
        for (MethodNode candidate : target.methods) {
            if (candidate.name.equals(method) && candidate.desc.equals(methodDescriptor)) {
                return makesTheCall(candidate);
            }
        }
        return false;
    }

    private boolean makesTheCall(MethodNode code) {
        for (AbstractInsnNode instruction : code.instructions) {
            if (instruction instanceof MethodInsnNode call && call.owner.equals(callOwner)
                    && call.name.equals(callName) && call.desc.equals(callDescriptor)) {
                return true;
            }
        }
        return false;
    }
}
