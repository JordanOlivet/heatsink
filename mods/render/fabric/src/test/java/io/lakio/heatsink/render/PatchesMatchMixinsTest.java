package io.lakio.heatsink.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Each patch is written twice: its {@code Patch} entry, which the plugin checks in the targeted class, and
 * its mixin's {@code @Redirect}, which Mixin applies. They must name the same method and call, or the check
 * passes on code the mixin does not patch.
 */
class PatchesMatchMixinsTest {

    private static final String REDIRECT = "Lorg/spongepowered/asm/mixin/injection/Redirect;";

    private static String resource(String path) throws IOException {
        try (InputStream in = PatchesMatchMixinsTest.class.getClassLoader().getResourceAsStream(path)) {
            assertNotNull(in, path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static AnnotationNode redirectOf(String mixin) throws IOException {
        String path = "io/lakio/heatsink/render/mixin/" + mixin + ".class";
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
                if (annotation.desc.equals(REDIRECT)) {
                    return annotation;
                }
            }
        }
        throw new AssertionError(mixin + " has no @Redirect");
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
        Matcher client = Pattern.compile("\"client\"\\s*:\\s*\\[([^]]*)]").matcher(resource("heatsink_render.mixins.json"));
        assertEquals(true, client.find());
        List<String> listed = new ArrayList<>();
        Matcher name = Pattern.compile("\"([^\"]+)\"").matcher(client.group(1));
        while (name.find()) {
            listed.add(name.group(1));
        }

        assertEquals(HeatsinkRenderMixinPlugin.PATCHES.keySet(), java.util.Set.copyOf(listed));
    }

    @Test
    void eachMixinRedirectsTheMethodAndCallItsPatchChecks() throws IOException {
        for (Patch patch : HeatsinkRenderMixinPlugin.PATCHES.values()) {
            AnnotationNode redirect = redirectOf(patch.mixin());
            AnnotationNode at = (AnnotationNode) value(redirect, "at");

            assertEquals(List.of(patch.method() + patch.methodDescriptor()), value(redirect, "method"), patch.mixin());
            assertEquals("L" + patch.callOwner() + ";" + patch.callName() + patch.callDescriptor(), value(at, "target"), patch.mixin());
        }
    }
}
