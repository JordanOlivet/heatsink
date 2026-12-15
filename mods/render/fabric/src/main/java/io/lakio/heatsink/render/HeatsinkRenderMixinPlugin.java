package io.lakio.heatsink.render;

import io.lakio.heatsink.core.Patch;
import io.lakio.heatsink.core.PatchPlugin;
import io.lakio.heatsink.core.Shape;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Heatsink: Render's patches, each with the code it was written against; {@link PatchPlugin} applies them where they fit. */
public final class HeatsinkRenderMixinPlugin extends PatchPlugin {

    // Read from FancyMenu 3.8.1 and JourneyMap 6.0.0-beta.66, the versions Wildcrest ships (2026-12-07);
    // ShapesFitTargetModsTest holds them against those jars. Each patch gives a class lookup its kept answer, which
    // is the same wherever the method makes it: that call is all it rests on. FancyMenu 3.9 tests an option before
    // its own.
    // Package-private for the tests, which tie each entry to its mixin and to the jars.
    static final Map<String, Patch> PATCHES = List.of(
            new Patch("FancyMenuMcefCheckMixin", "fancymenu", "de.keksuccino.fancymenu.util.mcef.MCEFUtil", "isMCEFLoaded",
                    List.of(Shape.calling("isMCEFLoaded", "()Z",
                            "INVOKESTATIC java/lang/Class.forName(Ljava/lang/String;ZLjava/lang/ClassLoader;)Ljava/lang/Class;")),
                    "heatsink$keptLookup",
                    "FancyMenu's check for MCEF, each client tick, answered from the kept lookup"),
            new Patch("JourneyMapReflectionMixin", "journeymap", "journeymap.common.util.ReflectionHelper", "isInstanceOf",
                    List.of(Shape.calling("isInstanceOf", "(Ljava/lang/Object;[Ljava/lang/String;)Z",
                            "INVOKESTATIC java/lang/Class.forName(Ljava/lang/String;)Ljava/lang/Class;")),
                    "heatsink$keptLookup",
                    "JourneyMap's class checks, such as the radar's Pokemon check for each entity, answered from the kept lookups")
    ).stream().collect(Collectors.toMap(Patch::mixin, Function.identity()));

    public HeatsinkRenderMixinPlugin() {
        // No client handler to set apart: the whole mod is client only.
        super("Heatsink: Render", PATCHES, Set.of());
    }
}
