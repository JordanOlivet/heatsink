package io.lakio.heatsink.tick;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
 * @param others the patch's other injectors, each with the method of the patched class it is made in, which the
 *     patch holds a shape of
 * @param elsewhere the methods of the mod's other classes the patch's reasoning also rests on (what a getter it
 *     reads back returns, what a method it skips does), by class
 */
public record Patch(String mixin, String modId, String foreignMixin, String handler, List<Shape> shapes,
                    String injector, String what, Map<String, List<Shape>> elsewhere, List<Landing> others) {

    /** A patch whose reasoning rests on the patched method's class alone. */
    public Patch(String mixin, String modId, String foreignMixin, String handler, List<Shape> shapes, String injector, String what) {
        this(mixin, modId, foreignMixin, handler, shapes, injector, what, Map.of(), List.of());
    }

    /** The same patch, also resting on these methods of another class of the mod (its binary name). */
    public Patch alsoRestingOn(String className, Shape... methods) {
        if (elsewhere.containsKey(className)) {
            throw new IllegalArgumentException(mixin + " already names what it rests on in " + className);
        }
        Map<String, List<Shape>> more = new LinkedHashMap<>(elsewhere);
        more.put(className, List.of(methods));
        return new Patch(mixin, modId, foreignMixin, handler, shapes, injector, what, Collections.unmodifiableMap(more), others);
    }

    /** An injector of the patch and the method it is made in. */
    public record Landing(String handler, String injector) {
    }

    /** The same patch, with more injectors in one of the methods it holds a shape of. */
    public Patch alsoInjecting(String handler, String... injectors) {
        shapeOf(handler);
        List<Landing> more = new ArrayList<>(others);
        for (String name : injectors) {
            more.add(new Landing(handler, name));
        }
        return new Patch(mixin, modId, foreignMixin, this.handler, shapes, injector, what, elsewhere, List.copyOf(more));
    }

    /** Every injector of the patch with the method it is made in, the one the patch is named by first. */
    public List<Landing> landings() {
        List<Landing> all = new ArrayList<>();
        all.add(new Landing(handler, injector));
        all.addAll(others);
        return all;
    }

    /** The shape of one of the patched class's methods. */
    public Shape shapeOf(String handler) {
        for (Shape shape : shapes) {
            if (shape.method().equals(handler)) {
                return shape;
            }
        }
        throw new IllegalArgumentException(mixin + " holds no shape of " + handler);
    }

    /** Whether the other class still has the methods the patch rests on, as they were read. */
    public boolean fitsElsewhere(String className, ClassNode otherClass) {
        for (Shape shape : elsewhere.get(className)) {
            if (!shape.fits(otherClass.methods)) {
                return false;
            }
        }
        return true;
    }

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
