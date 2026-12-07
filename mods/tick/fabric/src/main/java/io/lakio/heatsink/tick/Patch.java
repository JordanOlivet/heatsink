package io.lakio.heatsink.tick;

import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * One patch of another mod (ADR-007): the mixin that makes it, the mod it targets, and the shape of the
 * code it was written against. Tick's patches reach another mod's mixin handler (ADR-008), so the code read
 * is that handler, in the other mod's mixin class: a method that makes a given call. The mixin plugin applies
 * a patch only when the targeted mod is loaded and its handler still has that shape, whatever its version.
 *
 * @param mixin the mixin's simple class name, as the mixin configuration lists it
 * @param modId the targeted mod's id
 * @param foreignMixin the targeted mod's mixin class that holds the handler, its binary name
 * @param method the handler's name
 * @param methodDescriptor the handler's descriptor
 * @param callOwner the internal name of the class the call the patch relies on goes to
 * @param callName the name of that call
 * @param callDescriptor that call's descriptor
 * @param what what the patch does, for the log
 */
public record Patch(String mixin, String modId, String foreignMixin, String method, String methodDescriptor,
                    String callOwner, String callName, String callDescriptor, String what) {

    /** Whether the class holds the handler, and the handler makes the call. */
    public boolean fits(ClassNode handlerClass) {
        for (MethodNode candidate : handlerClass.methods) {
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
