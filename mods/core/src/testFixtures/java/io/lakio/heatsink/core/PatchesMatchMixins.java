package io.lakio.heatsink.core;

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
 * class and method, or the check passes on a method the mixin does not patch. A mod's test extends it with its
 * patches.
 */
public abstract class PatchesMatchMixins {

    private static final String TARGET_HANDLER = "Lcom/bawnorton/mixinsquared/TargetHandler;";
    private static final String MIXIN = "Lorg/spongepowered/asm/mixin/Mixin;";
    private static final String COERCE = "Lorg/spongepowered/asm/mixin/injection/Coerce;";

    private final String mixinConfig;
    private final String mixinPackage;
    private final Map<String, Patch> patches;
    private final Map<String, String> mojangNames;

    /**
     * @param mixinConfig the mod's mixin configuration file
     * @param mixinPackage the package of its mixins
     * @param patches its patches, by their mixin's simple class name
     * @param mojangNames the Minecraft classes a patched method's parameters name, from the intermediary names a
     *     shape uses (the targeted mod ships them) to the Mojang names the compiled mixin uses: the test has no
     *     mapping file, and an intermediary name missing from it fails the test
     */
    protected PatchesMatchMixins(String mixinConfig, String mixinPackage, Map<String, Patch> patches, Map<String, String> mojangNames) {
        this.mixinConfig = mixinConfig;
        this.mixinPackage = mixinPackage;
        this.patches = patches;
        this.mojangNames = mojangNames;
    }

    private String resource(String path) throws IOException {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream(path)) {
            assertNotNull(in, path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private ClassNode mixinClass(String mixin) throws IOException {
        String path = mixinPackage.replace('.', '/') + "/" + mixin + ".class";
        ClassNode node = new ClassNode();
        try (InputStream in = getClass().getClassLoader().getResourceAsStream(path)) {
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
        return injectorNamed(mixin, patch.injector());
    }

    private static MethodNode injectorNamed(ClassNode mixin, String name) {
        for (MethodNode method : mixin.methods) {
            if (method.name.equals(name)) {
                return method;
            }
        }
        throw new AssertionError(mixin.name + " has no method " + name);
    }

    private static AnnotationNode targetHandlerOf(MethodNode injector) {
        return annotation(annotations(injector.visibleAnnotations, injector.invisibleAnnotations), TARGET_HANDLER);
    }

    /** The patches of another mod's handler: their injector carries a @TargetHandler. */
    private List<Patch> handlerPatches() throws IOException {
        List<Patch> found = new ArrayList<>();
        for (Patch patch : patches.values()) {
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
        Matcher listed = Pattern.compile("\"(?:mixins|client|server)\"\\s*:\\s*\\[([^]]*)]").matcher(resource(mixinConfig));
        List<String> names = new ArrayList<>();
        while (listed.find()) {
            Matcher name = Pattern.compile("\"([^\"]+)\"").matcher(listed.group(1));
            while (name.find()) {
                names.add(name.group(1));
            }
        }

        assertEquals(patches.keySet(), Set.copyOf(names));
    }

    @Test
    void eachMixinTargetsTheMethodItsPatchChecks() throws IOException {
        for (Patch patch : patches.values()) {
          for (Patch.Landing landing : patch.landings()) {
            ClassNode mixin = mixinClass(patch.mixin());
            MethodNode injector = injectorNamed(mixin, landing.injector());
            AnnotationNode targetHandler = targetHandlerOf(injector);
            Shape shape = patch.shapeOf(landing.handler());

            if (targetHandler != null) {
                assertEquals(patch.foreignMixin(), value(targetHandler, "mixin"), landing.injector());
                assertEquals(landing.handler(), value(targetHandler, "name"), landing.injector());
                // A redirect in a handler: the call it takes is one the handler's shape holds.
                AnnotationNode redirection = injectorAnnotation(injector);
                if (redirection.desc.endsWith("/Redirect;")) {
                    Object at = value(redirection, "at");
                    String target = (String) value((AnnotationNode) (at instanceof List<?> list ? list.get(0) : at), "target");
                    String call = target.substring(1).replaceFirst(";", ".");
                    assertTrue(heldWhereMerged(shape, patch, mixin).stream().anyMatch(token -> token.endsWith(" " + call)),
                            landing.injector() + ": " + call);
                }
            } else {
                AnnotationNode declaration = annotation(annotations(mixin.visibleAnnotations, mixin.invisibleAnnotations), MIXIN);
                assertEquals(List.of(patch.foreignMixin()), value(declaration, "targets"), patch.mixin());
                AnnotationNode injection = injectorAnnotation(injector);
                assertEquals(List.of(landing.handler() + shape.descriptor()), value(injection, "method"), patch.mixin());
                // The call the injector targets is one the checked shape holds: "Lowner;nameDesc" as a call token's tail.
                // One @At for @Redirect, a list of them for the injectors that take several.
                // An injector at the method's head has no call: its place is the start the shape holds.
                Object at = value(injection, "at");
                AnnotationNode place = (AnnotationNode) (at instanceof List<?> list ? list.get(0) : at);
                if (!"HEAD".equals(value(place, "value"))) {
                    String target = (String) value(place, "target");
                    String call = target.substring(1).replaceFirst(";", ".");
                    assertTrue(shape.held().stream().anyMatch(token -> token.endsWith(" " + call)), patch.mixin() + ": " + call);
                }
            }
          }
        }
    }

    // An injector the patch does not name is checked by nothing: not by these tests, not by the plugin when it
    // looks whether the patch landed. With require = 0, a wrong name in it would drop it without a word.
    @Test
    void everyInjectorOfAMixinIsOneItsPatchNames() throws IOException {
        for (Patch patch : patches.values()) {
            List<String> named = patch.landings().stream().map(Patch.Landing::injector).toList();
            for (MethodNode method : mixinClass(patch.mixin()).methods) {
                boolean injects = false;
                for (AnnotationNode annotation : annotations(method.visibleAnnotations, method.invisibleAnnotations)) {
                    injects |= annotation.desc.startsWith("Lorg/spongepowered/asm/mixin/injection/") && annotation.values != null
                            && annotation.values.contains("method");
                }
                if (injects) {
                    assertTrue(named.contains(method.name), patch.mixin() + ": " + method.name + " is an injector its patch does not name");
                }
            }
        }
    }

    /**
     * The tokens a shape holds as an injector finds them. A handler's calls on its own mixin class (a method the
     * game class has, which the mixin class extends) are made on the game class once Mixin merges the handler there.
     */
    private List<String> heldWhereMerged(Shape shape, Patch patch, ClassNode mixin) {
        AnnotationNode declaration = annotation(annotations(mixin.visibleAnnotations, mixin.invisibleAnnotations), MIXIN);
        List<String> held = new ArrayList<>(shape.held());
        String foreign = " " + patch.foreignMixin().replace('.', '/') + ".";
        for (Object merged : (List<?>) value(declaration, "value")) {
            String mojang = ((Type) merged).getInternalName();
            mojangNames.forEach((intermediary, name) -> {
                if (name.equals(mojang)) {
                    shape.held().stream().filter(token -> token.contains(foreign))
                            .forEach(token -> held.add(token.replace(foreign, " " + intermediary + ".")));
                }
            });
        }
        return held;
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
            assertTrue((Integer) value(declaration, "priority") > 1000, patch.mixin());
            for (Patch.Landing landing : patch.landings()) {
                AnnotationNode injection = injectorAnnotation(injectorNamed(mixin, landing.injector()));
                assertEquals(List.of("@MixinSquared:Handler"), value(injection, "method"), landing.injector());
            }
        }
    }

    // The plugin checks in postApply that each injector landed (ADR-008, ADR-010): Mixin's own injectors are in
    // the class by then, MixinExtras' (@ModifyExpressionValue, @WrapOperation...) only after, so the check would
    // always say the patch did not apply.
    @Test
    void eachInjectorIsOneOfMixinsOwn() throws IOException {
        for (Patch patch : patches.values()) {
            for (Patch.Landing landing : patch.landings()) {
                String injection = injectorAnnotation(injectorNamed(mixinClass(patch.mixin()), landing.injector())).desc;

                assertTrue(injection.startsWith("Lorg/spongepowered/asm/mixin/injection/"), landing.injector() + ": " + injection);
            }
        }
    }

    // An injector that is required stops the game at start where its call is gone, instead of leaving the patch out;
    // the mixin configurations require by default (ADR-010, ADR-020).
    @Test
    void noInjectorIsRequired() throws IOException {
        for (Patch patch : patches.values()) {
            for (Patch.Landing landing : patch.landings()) {
                assertEquals(0, value(injectorAnnotation(injectorNamed(mixinClass(patch.mixin()), landing.injector())), "require"),
                        patch.mixin() + ": " + landing.injector());
            }
        }
    }

    // An @Inject takes the patched method's parameters (a handler's or a mod's own method's), then its callback
    // info, or the callback info alone; a @Redirect takes the redirected call's receiver and arguments, then the
    // patched method's parameters or nothing. A wrong type there fails when the class loads, whatever require = 0
    // says. A redirect's parameter marked @Coerce may be Object for a class of the other mod, which Heatsink does not
    // compile against.
    @Test
    void eachInjectorTakesTheParametersItsKindAllows() throws IOException {
        for (Patch patch : patches.values()) {
          for (Patch.Landing landing : patch.landings()) {
            ClassNode mixin = mixinClass(patch.mixin());
            MethodNode injector = injectorNamed(mixin, landing.injector());
            Shape shape = patch.shapeOf(landing.handler());
            Type[] arguments = Type.getMethodType(injector.desc).getArgumentTypes();
            // Only a redirect's @Coerce was proven in game (R-23.3).
            boolean redirect = injectorAnnotation(injector).desc.endsWith("/Redirect;");
            List<String> taken = new ArrayList<>();
            List<Boolean> coerced = new ArrayList<>();
            for (int index = 0; index < arguments.length; index++) {
                String type = naming(arguments[index]);
                if (!type.startsWith("Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo")) {
                    taken.add(type);
                    coerced.add(redirect && coerced(injector, index));
                }
            }
            List<String> methods = new ArrayList<>(List.of(Type.getMethodType(shape.descriptor()).getArgumentTypes()).stream()
                    .map(this::naming).toList());
            // A handler's own callback info is not passed on to an injector in it.
            methods.removeIf(type -> type.startsWith("Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo"));
            AnnotationNode injection = injectorAnnotation(injector);
            List<String> calls = new ArrayList<>();
            if (injection.desc.endsWith("/Redirect;")) {
                Object at = value(injection, "at");
                String target = (String) value((AnnotationNode) (at instanceof List<?> list ? list.get(0) : at), "target");
                String call = target.substring(1).replaceFirst(";", ".");
                List<String> held = targetHandlerOf(injector) != null ? heldWhereMerged(shape, patch, mixin) : shape.held();
                String token = held.stream().filter(candidate -> candidate.endsWith(" " + call)).findFirst()
                        .orElseThrow(() -> new AssertionError(landing.injector() + ": " + call + " is not in its shape"));
                if (!token.startsWith("INVOKESTATIC ")) {
                    calls.add(naming(Type.getObjectType(target.substring(1, target.indexOf(';')))));
                }
                List.of(Type.getArgumentTypes(target.substring(target.indexOf('(')))).forEach(type -> calls.add(naming(type)));
            }
            List<String> withTheMethods = new ArrayList<>(calls);
            withTheMethods.addAll(methods);
            assertTrue(takes(taken, coerced, calls) || takes(taken, coerced, withTheMethods),
                    landing.injector() + " takes " + taken + ", neither " + calls + " nor " + withTheMethods);
          }
        }
    }

    private static boolean takes(List<String> taken, List<Boolean> coerced, List<String> expected) {
        if (taken.size() != expected.size()) {
            return false;
        }
        for (int index = 0; index < taken.size(); index++) {
            if (!taken.get(index).equals(expected.get(index)) && !(coerced.get(index) && coercible(taken.get(index), expected.get(index)))) {
                return false;
            }
        }
        return true;
    }

    // A @Redirect hands back what the redirected call returned: another type fails when the class loads.
    @Test
    void eachRedirectReturnsWhatItsCallReturns() throws IOException {
        for (Patch patch : patches.values()) {
            for (Patch.Landing landing : patch.landings()) {
                MethodNode injector = injectorNamed(mixinClass(patch.mixin()), landing.injector());
                AnnotationNode injection = injectorAnnotation(injector);
                if (!injection.desc.endsWith("/Redirect;")) {
                    continue;
                }
                Object at = value(injection, "at");
                String target = (String) value((AnnotationNode) (at instanceof List<?> list ? list.get(0) : at), "target");

                assertEquals(naming(Type.getReturnType(target.substring(target.indexOf('(')))), naming(Type.getReturnType(injector.desc)),
                        landing.injector());
            }
        }
    }

    /** Whether a type an injector takes stands, through @Coerce, for an object type of the other mod. */
    private static boolean coercible(String handed, String expected) {
        return handed.equals("Ljava/lang/Object;") && expected.startsWith("L");
    }

    /** Whether the injector's parameter at that index is marked @Coerce. */
    private static boolean coerced(MethodNode injector, int index) {
        for (List<AnnotationNode>[] parameters : List.of(nonNull(injector.visibleParameterAnnotations), nonNull(injector.invisibleParameterAnnotations))) {
            if (index < parameters.length && parameters[index] != null && annotation(parameters[index], COERCE) != null) {
                return true;
            }
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    private static List<AnnotationNode>[] nonNull(List<AnnotationNode>[] parameters) {
        return parameters == null ? new List[0] : parameters;
    }

    // A member another mod's mixin merged into a game class, read by a @Shadow that is not remapped, is not there
    // without that mod's version of it, and a missing shadow fails the mixin: one of the patch's shapes names it,
    // so the patch is left out first (ADR-019).
    @Test
    void eachShadowedMemberOfTheOtherModIsNamedByAShape() throws IOException {
        for (Patch patch : patches.values()) {
            ClassNode mixin = mixinClass(patch.mixin());
            List<String> tokens = new ArrayList<>();
            patch.shapes().forEach(shape -> tokens.addAll(shape.held()));
            patch.elsewhere().values().forEach(shapes -> shapes.forEach(shape -> tokens.addAll(shape.held())));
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

    /** A parameter type in Mojang's names. */
    private String naming(Type type) {
        Type element = type.getSort() == Type.ARRAY ? type.getElementType() : type;
        if (element.getSort() != Type.OBJECT || !element.getInternalName().startsWith("net/minecraft/class_")) {
            return type.getDescriptor();
        }
        String mojang = mojangNames.get(element.getInternalName());
        assertNotNull(mojang, "no Mojang name for " + element.getInternalName() + ": add it to the names the test is given");
        return type.getDescriptor().replace(element.getInternalName(), mojang);
    }
}
