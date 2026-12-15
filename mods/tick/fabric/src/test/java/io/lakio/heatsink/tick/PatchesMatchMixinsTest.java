package io.lakio.heatsink.tick;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Each patch is written twice: its {@code Patch} entry, which the plugin checks in the other mod's class,
 * and its mixin, which Mixin applies: a {@code @TargetHandler} for another mod's handler, which MixinSquared
 * reaches, or the mixin's target and its injector's method for the mod's own method. They must name the same
 * class and method, or the check passes on a method the mixin does not patch.
 */
class PatchesMatchMixinsTest {

    private static final String TARGET_HANDLER = "Lcom/bawnorton/mixinsquared/TargetHandler;";
    private static final String MIXIN = "Lorg/spongepowered/asm/mixin/Mixin;";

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

    /** The patch's injector method, named as the patch names it. */
    private static MethodNode injectorOf(ClassNode mixin, Patch patch) {
        for (MethodNode method : mixin.methods) {
            if (method.name.equals(patch.injector())) {
                return method;
            }
        }
        throw new AssertionError(mixin.name + " has no method " + patch.injector());
    }

    private static AnnotationNode targetHandlerOf(MethodNode injector) {
        return annotation(annotations(injector.visibleAnnotations, injector.invisibleAnnotations), TARGET_HANDLER);
    }

    /** The patches of another mod's handler: their injector carries a @TargetHandler. */
    private static List<Patch> handlerPatches() throws IOException {
        List<Patch> found = new ArrayList<>();
        for (Patch patch : HeatsinkTickMixinPlugin.PATCHES.values()) {
            if (targetHandlerOf(injectorOf(mixinClass(patch.mixin()), patch)) != null) {
                found.add(patch);
            }
        }
        return found;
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
    void eachMixinTargetsTheMethodItsPatchChecks() throws IOException {
        for (Patch patch : HeatsinkTickMixinPlugin.PATCHES.values()) {
            ClassNode mixin = mixinClass(patch.mixin());
            MethodNode injector = injectorOf(mixin, patch);
            AnnotationNode targetHandler = targetHandlerOf(injector);

            if (targetHandler != null) {
                assertEquals(patch.foreignMixin(), value(targetHandler, "mixin"), patch.mixin());
                assertEquals(patch.handler(), value(targetHandler, "name"), patch.mixin());
            } else {
                AnnotationNode declaration = annotation(annotations(mixin.visibleAnnotations, mixin.invisibleAnnotations), MIXIN);
                assertEquals(List.of(patch.foreignMixin()), value(declaration, "targets"), patch.mixin());
                AnnotationNode injection = injectorAnnotation(injector);
                assertEquals(List.of(patch.handler() + patch.handlerDescriptor()), value(injection, "method"), patch.mixin());
                // The call the injector targets is one the checked shape holds: "Lowner;nameDesc" as a call token's tail.
                // One @At for @Redirect, a list of them for the injectors that take several.
                // An injector at the method's head has no call: its place is the start the shape holds.
                Object at = value(injection, "at");
                AnnotationNode place = (AnnotationNode) (at instanceof List<?> list ? list.get(0) : at);
                if (!"HEAD".equals(value(place, "value"))) {
                    String target = (String) value(place, "target");
                    String call = target.substring(1).replaceFirst(";", ".");
                    assertTrue(patch.shapes().get(0).start().stream().anyMatch(token -> token.endsWith(" " + call)), patch.mixin() + ": " + call);
                }
            }
        }
    }

    /** The injector's own annotation (@Inject, @ModifyExpressionValue...): the one that names a method. */
    private static AnnotationNode injectorAnnotation(MethodNode injector) {
        for (AnnotationNode annotation : annotations(injector.visibleAnnotations, injector.invisibleAnnotations)) {
            for (int index = 0; index < annotation.values.size(); index += 2) {
                if (annotation.values.get(index).equals("method")) {
                    return annotation;
                }
            }
        }
        throw new AssertionError(injector.name + " has no injector annotation");
    }

    // MixinSquared places an injector in a handler when its method is this selector, and the handler is only
    // there once the other mod's mixin, at the default priority 1000, is merged.
    @Test
    void eachMixinRunsAfterThePatchedModsAndUsesTheHandlerSelector() throws IOException {
        for (Patch patch : handlerPatches()) {
            ClassNode mixin = mixinClass(patch.mixin());
            AnnotationNode declaration = annotation(annotations(mixin.visibleAnnotations, mixin.invisibleAnnotations), MIXIN);
            AnnotationNode injection = injectorAnnotation(injectorOf(mixin, patch));

            assertTrue((Integer) value(declaration, "priority") > 1000, patch.mixin());
            assertEquals(List.of("@MixinSquared:Handler"), value(injection, "method"), patch.mixin());
        }
    }

    // The plugin checks in postApply that each injector landed (ADR-008, ADR-010): Mixin's own injectors are in
    // the class by then, MixinExtras' (@ModifyExpressionValue, @WrapOperation...) only after, so the check would
    // always say the patch did not apply.
    @Test
    void eachInjectorIsOneOfMixinsOwn() throws IOException {
        for (Patch patch : HeatsinkTickMixinPlugin.PATCHES.values()) {
            String injection = injectorAnnotation(injectorOf(mixinClass(patch.mixin()), patch)).desc;

            assertTrue(injection.startsWith("Lorg/spongepowered/asm/mixin/injection/"), patch.mixin() + ": " + injection);
        }
    }

    // An @Inject takes the patched method's parameters (a handler's or a mod's own method's), then its callback
    // info, or the callback info alone; a @Redirect takes the redirected call's receiver and arguments, then the
    // patched method's parameters or nothing. A wrong type there fails when the class loads, whatever require = 0
    // says.
    @Test
    void eachInjectorTakesTheParametersItsKindAllows() throws IOException {
        for (Patch patch : HeatsinkTickMixinPlugin.PATCHES.values()) {
            MethodNode injector = injectorOf(mixinClass(patch.mixin()), patch);
            List<String> taken = new ArrayList<>(List.of(Type.getMethodType(injector.desc).getArgumentTypes()).stream()
                    .map(PatchesMatchMixinsTest::naming).toList());
            taken.removeIf(type -> type.startsWith("Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo"));
            List<String> methods = new ArrayList<>(List.of(Type.getMethodType(patch.handlerDescriptor()).getArgumentTypes()).stream()
                    .map(PatchesMatchMixinsTest::naming).toList());
            // A handler's own callback info is not passed on to an injector in it.
            methods.removeIf(type -> type.startsWith("Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo"));
            AnnotationNode injection = injectorAnnotation(injector);
            List<String> calls = new ArrayList<>();
            if (injection.desc.endsWith("/Redirect;")) {
                Object at = value(injection, "at");
                String target = (String) value((AnnotationNode) (at instanceof List<?> list ? list.get(0) : at), "target");
                String call = target.substring(1).replaceFirst(";", ".");
                String token = patch.shapes().get(0).start().stream().filter(candidate -> candidate.endsWith(" " + call)).findFirst()
                        .orElseThrow(() -> new AssertionError(patch.mixin() + ": " + call + " is not in its shape"));
                if (!token.startsWith("INVOKESTATIC ")) {
                    calls.add(naming(Type.getObjectType(target.substring(1, target.indexOf(';')))));
                }
                List.of(Type.getArgumentTypes(target.substring(target.indexOf('(')))).forEach(type -> calls.add(naming(type)));
            }
            List<String> withTheMethods = new ArrayList<>(calls);
            withTheMethods.addAll(methods);
            assertTrue(taken.equals(calls) || taken.equals(withTheMethods),
                    patch.mixin() + " takes " + taken + ", neither " + calls + " nor " + withTheMethods);
        }
    }

    // A @Redirect hands back what the redirected call returned: another type fails when the class loads.
    @Test
    void eachRedirectReturnsWhatItsCallReturns() throws IOException {
        for (Patch patch : HeatsinkTickMixinPlugin.PATCHES.values()) {
            MethodNode injector = injectorOf(mixinClass(patch.mixin()), patch);
            AnnotationNode injection = injectorAnnotation(injector);
            if (!injection.desc.endsWith("/Redirect;")) {
                continue;
            }
            Object at = value(injection, "at");
            String target = (String) value((AnnotationNode) (at instanceof List<?> list ? list.get(0) : at), "target");

            assertEquals(naming(Type.getReturnType(target.substring(target.indexOf('(')))), naming(Type.getReturnType(injector.desc)),
                    patch.mixin());
        }
    }

    // A member another mod's mixin merged into a game class, read by a @Shadow that is not remapped, is not there
    // without that mod's version of it, and a missing shadow fails the mixin: one of the patch's shapes names it,
    // so the patch is left out first (ADR-019).
    @Test
    void eachShadowedMemberOfTheOtherModIsNamedByAShape() throws IOException {
        for (Patch patch : HeatsinkTickMixinPlugin.PATCHES.values()) {
            ClassNode mixin = mixinClass(patch.mixin());
            List<String> tokens = new ArrayList<>();
            patch.shapes().forEach(shape -> tokens.addAll(shape.start()));
            patch.elsewhere().values().forEach(shapes -> shapes.forEach(shape -> tokens.addAll(shape.start())));
            List<String> shadowed = new ArrayList<>();
            for (FieldNode field : mixin.fields) {
                if (shadowsTheOtherMod(annotations(field.visibleAnnotations, field.invisibleAnnotations))) {
                    shadowed.add(field.name);
                }
            }
            for (MethodNode method : mixin.methods) {
                if (shadowsTheOtherMod(annotations(method.visibleAnnotations, method.invisibleAnnotations))) {
                    shadowed.add(method.name);
                }
            }
            for (String member : shadowed) {
                assertTrue(tokens.stream().anyMatch(token -> token.endsWith("." + member) || token.contains("." + member + "(")),
                        patch.mixin() + " shadows " + member + ", which none of its shapes names");
            }
        }
    }

    /** Whether the member has a @Shadow with remap = false: a member of another mod, not of the game. */
    private static boolean shadowsTheOtherMod(List<AnnotationNode> annotations) {
        for (AnnotationNode annotation : annotations) {
            if (annotation.desc.equals("Lorg/spongepowered/asm/mixin/Shadow;") && annotation.values != null) {
                for (int index = 0; index < annotation.values.size(); index += 2) {
                    if (annotation.values.get(index).equals("remap") && Boolean.FALSE.equals(annotation.values.get(index + 1))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * The Minecraft classes a handler's parameters name, from the intermediary names a shape uses (the targeted
     * mod ships them) to the Mojang names the compiled mixin uses; the test has no mapping file, so a new one is
     * added here, and an intermediary name missing from it fails the test.
     */
    private static final Map<String, String> MOJANG_NAMES = Map.of(
            "net/minecraft/class_1297", "net/minecraft/world/entity/Entity",
            "net/minecraft/class_1299", "net/minecraft/world/entity/EntityType",
            "net/minecraft/class_2338", "net/minecraft/core/BlockPos",
            "net/minecraft/class_4050", "net/minecraft/world/entity/Pose",
            "net/minecraft/class_1309", "net/minecraft/world/entity/LivingEntity");

    /** A parameter type in Mojang's names. */
    private static String naming(Type type) {
        Type element = type.getSort() == Type.ARRAY ? type.getElementType() : type;
        if (element.getSort() != Type.OBJECT || !element.getInternalName().startsWith("net/minecraft/class_")) {
            return type.getDescriptor();
        }
        String mojang = MOJANG_NAMES.get(element.getInternalName());
        assertNotNull(mojang, "no Mojang name for " + element.getInternalName() + ": add it to MOJANG_NAMES");
        return type.getDescriptor().replace(element.getInternalName(), mojang);
    }
}
