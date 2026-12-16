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
    // ShapesFitTargetModsTest holds them against those jars. These two give a class lookup its kept answer, which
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
                    "JourneyMap's class checks, such as the radar's Pokemon check for each entity, answered from the kept lookups"),
            // Read from Cosy Critters 0.3.3 (Wildcrest, 2026-12-16). The moth spawn's start, up to its night test: the
            // biome looked up and only tested against the overworld's tag, nothing drawn or changed before the night
            // test, which returns by day. The patch computes that test itself (MothHours), so it rests on its shape.
            new Patch("CosyCrittersMothMixin", "cosycritters", "pigcart.cosycritters.CosyCritters", "trySpawnMoth",
                    List.of(new Shape("trySpawnMoth", "(Lnet/minecraft/class_638;Lnet/minecraft/class_2338;)V", List.of(
                            "GETSTATIC pigcart/cosycritters/config/ConfigManager.config",
                            "GETFIELD pigcart/cosycritters/config/ConfigData.spawnMoth",
                            "IFEQ>RETURN",
                            "GETSTATIC pigcart/cosycritters/CosyCritters.moths",
                            "GETSTATIC pigcart/cosycritters/config/ConfigManager.config",
                            "GETFIELD pigcart/cosycritters/config/ConfigData.maxMoths",
                            "IF_ICMPGE>RETURN",
                            "ALOAD 0",
                            "ALOAD 1",
                            "INVOKEVIRTUAL net/minecraft/class_638.method_23753(Lnet/minecraft/class_2338;)Lnet/minecraft/class_6880;",
                            "GETSTATIC pigcart/cosycritters/CosyCritters.IS_OVERWORLD",
                            "INVOKEINTERFACE net/minecraft/class_6880.method_40220(Lnet/minecraft/class_6862;)Z",
                            "IFEQ>RETURN",
                            "ALOAD 0",
                            "INVOKESTATIC pigcart/cosycritters/Util.isDay(Lnet/minecraft/class_1937;)Z",
                            "IFNE>RETURN"))),
                    "heatsink$biomeByNight",
                    "Cosy Critters' moth spawn, for each block the client animates, skips the biome lookup by day")
                    .alsoRestingOn("pigcart.cosycritters.Util",
                            new Shape("isDay", "(Lnet/minecraft/class_1937;)Z", List.of(
                                    "ALOAD 0",
                                    "INVOKEVIRTUAL net/minecraft/class_1937.method_30271()J",
                                    "LDC 24000",
                                    "LREM",
                                    "LDC 13000",
                                    "LCMP",
                                    "IFGE",
                                    "ICONST_1",
                                    "GOTO>IRETURN",
                                    "ICONST_0",
                                    "IRETURN"))),
            // Read from Cobblemon 1.8.4 with ModernFix 5.25.1 (Wildcrest, 2026-12-16). The model is kept for the
            // location asked, until the model manager reloads: the same answer wherever the handler asks it, so the
            // call is all the patch rests on.
            new Patch("CobblemonKeptItemModelMixin", "cobblemon", "com.cobblemon.mod.common.mixin.client.ItemRendererMixin",
                    "cobblemon$overrideItemModel",
                    List.of(Shape.calling("cobblemon$overrideItemModel",
                            "(Lnet/minecraft/class_1799;Lnet/minecraft/class_811;ZLnet/minecraft/class_4587;Lnet/minecraft/class_4597;II"
                                    + "Lnet/minecraft/class_1087;Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V",
                            "INVOKEVIRTUAL net/minecraft/class_1092.method_4742(Lnet/minecraft/class_1091;)Lnet/minecraft/class_1087;")),
                    "heatsink$keptModel",
                    "Cobblemon's 2D item models, asked twice on each draw in a menu, kept until the models reload")
    ).stream().collect(Collectors.toMap(Patch::mixin, Function.identity()));

    public HeatsinkRenderMixinPlugin() {
        // No client handler to set apart: the whole mod is client only.
        super("Heatsink: Render", PATCHES, Set.of());
    }
}
