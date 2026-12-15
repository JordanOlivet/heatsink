package io.lakio.heatsink.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

class PatchTest {

    private static final Shape HANDLER = new Shape("handler", "()V", List.of("ALOAD 0", "RETURN"));
    private static final Shape GETTER = new Shape("getter", "()V", List.of("ALOAD 0", "RETURN"));

    /** A class with one method that loads this and returns, or only returns. */
    private static ClassNode classWith(String method, boolean loadsThis) {
        ClassNode node = new ClassNode();
        MethodNode code = new MethodNode(Opcodes.ACC_PUBLIC, method, "()V", null, null);
        if (loadsThis) {
            code.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        }
        code.instructions.add(new InsnNode(Opcodes.RETURN));
        node.methods.add(code);
        return node;
    }

    private static Patch patch() {
        return new Patch("Mixin", "mod", "mod.HandlerClass", "handler", List.of(HANDLER), "injector", "what")
                .alsoRestingOn("mod.OtherClass", GETTER);
    }

    @Test
    void aPatchNamesTheOtherClassesItRestsOn() {
        assertEquals(Set.of("mod.OtherClass"), patch().elsewhere().keySet());
        assertEquals(Map.of(), new Patch("Mixin", "mod", "mod.HandlerClass", "handler", List.of(HANDLER), "injector", "what").elsewhere());
    }

    @Test
    void theOtherClassFitsWhileItsMethodKeepsItsShape() {
        assertTrue(patch().fitsElsewhere("mod.OtherClass", classWith("getter", true)));
    }

    @Test
    void theOtherClassNoLongerFitsOnceItsMethodChanged() {
        assertFalse(patch().fitsElsewhere("mod.OtherClass", classWith("getter", false)));
    }

    @Test
    void theOtherClassNoLongerFitsOnceItsMethodIsGone() {
        assertFalse(patch().fitsElsewhere("mod.OtherClass", classWith("another", true)));
    }

    // A second naming of one class would drop the first: all of a class's methods go in one naming.
    @Test
    void aClassIsNamedOnce() {
        assertThrows(IllegalArgumentException.class, () -> patch().alsoRestingOn("mod.OtherClass", HANDLER));
    }

    private static final Shape SECOND = new Shape("second", "(I)V", List.of("RETURN"));

    private static Patch withTwoHandlers() {
        return new Patch("Mixin", "mod", "mod.HandlerClass", "handler", List.of(HANDLER, SECOND), "injector", "what")
                .alsoInjecting("handler", "another").alsoInjecting("second", "third");
    }

    @Test
    void aPatchListsEveryInjectorWithItsHandlerTheNamedOneFirst() {
        assertEquals(List.of(new Patch.Landing("handler", "injector"), new Patch.Landing("handler", "another"),
                new Patch.Landing("second", "third")), withTwoHandlers().landings());
        assertEquals(List.of(new Patch.Landing("handler", "injector")), patch().landings());
    }

    @Test
    void aHandlersShapeIsFoundByItsName() {
        assertEquals(SECOND, withTwoHandlers().shapeOf("second"));
        assertEquals(HANDLER, withTwoHandlers().shapeOf("handler"));
    }

    // An injector in a method the patch holds no shape of would land in code nothing checked.
    @Test
    void anInjectorIntoAMethodWithoutAShapeIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> patch().alsoInjecting("unknown", "another"));
    }

    // The patched method's own class keeps its own check: the other class's shapes are not asked of it.
    @Test
    void theHandlersClassIsCheckedOnItsOwnShapes() {
        assertTrue(patch().fits(classWith("handler", true)));
    }
}
