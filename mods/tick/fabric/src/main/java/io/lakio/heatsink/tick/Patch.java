package io.lakio.heatsink.tick;

import java.util.List;
import org.objectweb.asm.tree.ClassNode;

/**
 * One patch of another mod (ADR-007, ADR-008): the mixin that makes it, the mod it targets, and the code it
 * was written against. A patch reaches another mod's mixin handler, read in that mod's mixin class, or one of
 * the mod's own methods, read in its class: the method's start, and any method its reasoning also rests on
 * (a lambda the handler filters with), each as a {@link Shape}. The mixin plugin applies a patch only when the targeted mod is
 * loaded and every shape still fits, whatever the mod's version.
 *
 * @param mixin the mixin's simple class name, as the mixin configuration lists it
 * @param modId the targeted mod's id, also the middle part of its merged handlers' names
 * @param foreignMixin the targeted mod's class that holds the patched method, its binary name: the mixin
 *     class of a handler, or the mod's own class
 * @param handler the patched method's name: a handler's, as the injector's {@code @TargetHandler} names it,
 *     or the mod's own method's
 * @param shapes the patched method's start first, then the other methods the patch relies on
 * @param injector the name of the patch's own injector method, looked for in the merged class
 * @param what what the patch does, for the log
 */
public record Patch(String mixin, String modId, String foreignMixin, String handler, List<Shape> shapes,
                    String injector, String what) {

    /** Whether every method the patch relies on is in the class, with the start it was written against. */
    public boolean fits(ClassNode handlerClass) {
        for (Shape shape : shapes) {
            if (!shape.fits(handlerClass.methods)) {
                return false;
            }
        }
        return true;
    }

    /** The patched method's descriptor: the first shape is its. */
    public String handlerDescriptor() {
        return shapes.get(0).descriptor();
    }
}
