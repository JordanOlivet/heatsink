package io.lakio.heatsink.tick;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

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

    private static String resource(String path) throws IOException {
        try (InputStream in = PatchesMatchMixinsTest.class.getClassLoader().getResourceAsStream(path)) {
            assertNotNull(in, path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static AnnotationNode targetHandlerOf(String mixin) throws IOException {
        String path = "io/lakio/heatsink/tick/mixin/" + mixin + ".class";
        ClassNode node = new ClassNode();
        try (InputStream in = PatchesMatchMixinsTest.class.getClassLoader().getResourceAsStream(path)) {
            assertNotNull(in, path);
            new ClassReader(in).accept(node, ClassReader.SKIP_CODE);
        }
        for (MethodNode method : node.methods) {
            List<AnnotationNode> annotations = new ArrayList<>();
            if (method.visibleAnnotations != null) {
                annotations.addAll(method.visibleAnnotations);
            }
            if (method.invisibleAnnotations != null) {
                annotations.addAll(method.invisibleAnnotations);
            }
            for (AnnotationNode annotation : annotations) {
                if (annotation.desc.equals(TARGET_HANDLER)) {
                    return annotation;
                }
            }
        }
        throw new AssertionError(mixin + " has no @TargetHandler");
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
            AnnotationNode targetHandler = targetHandlerOf(patch.mixin());

            assertEquals(patch.foreignMixin(), value(targetHandler, "mixin"), patch.mixin());
            assertEquals(patch.method(), value(targetHandler, "name"), patch.mixin());
        }
    }
}
