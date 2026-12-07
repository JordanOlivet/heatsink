package io.lakio.heatsink.tick;

import java.util.List;
import org.objectweb.asm.tree.ClassNode;

/**
 * One patch of another mod (ADR-007, ADR-008): the mixin that makes it, the mod it targets, and the code it
 * was written against. Tick's patches reach another mod's mixin handler, so that code is read in the other
 * mod's mixin class: the handler's start, and any method its reasoning also rests on (a lambda the handler
 * filters with), each as a {@link Shape}. The mixin plugin applies a patch only when the targeted mod is
 * loaded and every shape still fits, whatever the mod's version.
 *
 * @param mixin the mixin's simple class name, as the mixin configuration lists it
 * @param modId the targeted mod's id, also the middle part of its merged handlers' names
 * @param foreignMixin the targeted mod's mixin class that holds the handler, its binary name
 * @param handler the handler's name, as the injector's {@code @TargetHandler} names it
 * @param shapes the handler's start first, then the other methods the patch relies on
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

    /** The handler's descriptor: the first shape is the handler's. */
    public String handlerDescriptor() {
        return shapes.get(0).descriptor();
    }
}
