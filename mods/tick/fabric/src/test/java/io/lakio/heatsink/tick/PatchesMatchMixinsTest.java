package io.lakio.heatsink.tick;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Each patch is written twice: its {@code Patch} entry, which the plugin checks in the other mod's mixin
 * class, and its mixin's {@code @TargetHandler}, which MixinSquared applies. They must name the same mixin
 * class and handler, or the check passes on a handler the mixin does not patch.
 */
class PatchesMatchMixinsTest {

    private static final String TARGET_HANDLER = "Lcom/bawnorton/mixinsquared/TargetHandler;";
    private static final String MIXIN = "Lorg/spongepowered/asm/mixin/Mixin;";
    private static final String INJECT = "Lorg/spongepowered/asm/mixin/injection/Inject;";

    private static String resource(String path) throws IOException {
        try (InputStream in = PatchesMatchMixinsTest.class.getClassLoader().getResourceAsStream(path)) {
            assertNotNull(in, path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static ClassNode mixinClass(String mixin) throws IOException {
        String path = "io/lakio/heatsink/tick/mixin/" + mixin + ".class";
        ClassNode node = new ClassNode();
        try (InputStream in = PatchesMatchMixinsTest.class.getClassLoader().getResourceAsStream(path)) {
            assertNotNull(in, path);
            new ClassReader(in).accept(node, ClassReader.SKIP_CODE);
        }
        return node;
    }

    private static List<AnnotationNode> annotations(List<AnnotationNode> visible, List<AnnotationNode> invisible) {
        List<AnnotationNode> annotations = new ArrayList<>();
        if (visible != null) {
            annotations.addAll(visible);
        }
        if (invisible != null) {
            annotations.addAll(invisible);
        }
        return annotations;
    }

    private static AnnotationNode annotation(List<AnnotationNode> annotations, String descriptor) {
        for (AnnotationNode annotation : annotations) {
            if (annotation.desc.equals(descriptor)) {
                return annotation;
            }
        }
        return null;
    }

    /** The patch's injector method: the one annotated @TargetHandler. */
    private static MethodNode injectorOf(ClassNode mixin) {
        for (MethodNode method : mixin.methods) {
            if (annotation(annotations(method.visibleAnnotations, method.invisibleAnnotations), TARGET_HANDLER) != null) {
                return method;
            }
        }
        throw new AssertionError(mixin.name + " has no @TargetHandler");
    }

    private static Object value(AnnotationNode annotation, String name) {
        for (int index = 0; index < annotation.values.size(); index += 2) {
            if (annotation.values.get(index).equals(name)) {
                return annotation.values.get(index + 1);
            }
        }
        throw new AssertionError("no " + name + " in " + annotation.desc);
    }

    @Test
    void everyListedMixinHasAPatch() throws IOException {
        Matcher listed = Pattern.compile("\"mixins\"\\s*:\\s*\\[([^]]*)]").matcher(resource("heatsink_tick.mixins.json"));
        assertEquals(true, listed.find());
        List<String> names = new ArrayList<>();
        Matcher name = Pattern.compile("\"([^\"]+)\"").matcher(listed.group(1));
        while (name.find()) {
            names.add(name.group(1));
        }

        assertEquals(HeatsinkTickMixinPlugin.PATCHES.keySet(), Set.copyOf(names));
    }

    @Test
    void eachMixinTargetsTheHandlerItsPatchChecks() throws IOException {
        for (Patch patch : HeatsinkTickMixinPlugin.PATCHES.values()) {
            MethodNode injector = injectorOf(mixinClass(patch.mixin()));
            AnnotationNode targetHandler = annotation(annotations(injector.visibleAnnotations, injector.invisibleAnnotations), TARGET_HANDLER);

            assertEquals(patch.foreignMixin(), value(targetHandler, "mixin"), patch.mixin());
            assertEquals(patch.handler(), value(targetHandler, "name"), patch.mixin());
            assertEquals(patch.injector(), injector.name, patch.mixin());
        }
    }

    // MixinSquared places an injector in a handler when its method is this selector, and the handler is only
    // there once the other mod's mixin, at the default priority 1000, is merged.
    @Test
    void eachMixinRunsAfterThePatchedModsAndUsesTheHandlerSelector() throws IOException {
        for (Patch patch : HeatsinkTickMixinPlugin.PATCHES.values()) {
            ClassNode mixin = mixinClass(patch.mixin());
            AnnotationNode declaration = annotation(annotations(mixin.visibleAnnotations, mixin.invisibleAnnotations), MIXIN);
            MethodNode injector = injectorOf(mixin);
            AnnotationNode inject = annotation(annotations(injector.visibleAnnotations, injector.invisibleAnnotations), INJECT);

            assertTrue((Integer) value(declaration, "priority") > 1000, patch.mixin());
            assertEquals(List.of("@MixinSquared:Handler"), value(inject, "method"), patch.mixin());
        }
    }

    // An injector at a handler's head takes the handler's parameters, then its callback info.
    @Test
    void eachInjectorTakesItsHandlersParameters() throws IOException {
        for (Patch patch : HeatsinkTickMixinPlugin.PATCHES.values()) {
            Type handler = Type.getMethodType(patch.handlerDescriptor());
            Type injector = Type.getMethodType(injectorOf(mixinClass(patch.mixin())).desc);

            assertEquals(List.of(handler.getArgumentTypes()),
                    List.of(injector.getArgumentTypes()).subList(0, handler.getArgumentTypes().length), patch.mixin());
        }
    }
}
