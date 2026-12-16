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
                    "Cobblemon's 2D item models, asked twice on each draw in a menu, kept until the models reload"),
            // Read from Wavify 1.5.0 (Wildcrest, 2026-12-16). The walk's river test answered from the positions it
            // already asked, cleared at the walk's start: it rests on that call, on the test, which asks a position's
            // biome and then its eight neighbours', and on what makes a biome a river's, both computed again here.
            new Patch("WavifyRiverMemoMixin", "wavify", "net.superkat.wavify.wave.RiverSpawner", "findCandidates",
                    List.of(Shape.calling("findCandidates", "(Lnet/minecraft/class_746;)Ljava/util/List;",
                            "INVOKESTATIC net/superkat/wavify/river/RiverFlow.isRiverWater(Lnet/minecraft/class_638;Lnet/minecraft/class_2338;)Z")),
                    "heatsink$keptRiverWater",
                    "Wavify's river wave spawner, every ten ticks, asks each biome of its walk once")
                    .alsoInjecting("findCandidates", "heatsink$newWalk")
                    .alsoRestingOn("net.superkat.wavify.river.RiverFlow",
                            new Shape("isRiverWater", "(Lnet/minecraft/class_638;Lnet/minecraft/class_2338;)Z", List.of(
                                    "ALOAD 0",
                                    "ALOAD 1",
                                    "INVOKEVIRTUAL net/minecraft/class_638.method_23753(Lnet/minecraft/class_2338;)Lnet/minecraft/class_6880;",
                                    "INVOKESTATIC net/superkat/wavify/util/WaterBiomes.isRiver(Lnet/minecraft/class_6880;)Z",
                                    "IFEQ",
                                    "ICONST_1",
                                    "IRETURN",
                                    "NEW net/minecraft/class_2338$class_2339",
                                    "DUP",
                                    "INVOKESPECIAL net/minecraft/class_2338$class_2339.<init>()V",
                                    "ASTORE 2",
                                    "ICONST_M1",
                                    "ISTORE 3",
                                    "ILOAD 3",
                                    "ICONST_1",
                                    "IF_ICMPGT",
                                    "ICONST_M1",
                                    "ISTORE 4",
                                    "ILOAD 4",
                                    "ICONST_1",
                                    "IF_ICMPGT",
                                    "ILOAD 3",
                                    "IFNE",
                                    "ILOAD 4",
                                    "IFNE",
                                    "GOTO",
                                    "ALOAD 2",
                                    "ALOAD 1",
                                    "INVOKEVIRTUAL net/minecraft/class_2338.method_10263()I",
                                    "ILOAD 3",
                                    "IADD",
                                    "ALOAD 1",
                                    "INVOKEVIRTUAL net/minecraft/class_2338.method_10264()I",
                                    "ALOAD 1",
                                    "INVOKEVIRTUAL net/minecraft/class_2338.method_10260()I",
                                    "ILOAD 4",
                                    "IADD",
                                    "INVOKEVIRTUAL net/minecraft/class_2338$class_2339.method_10103(III)Lnet/minecraft/class_2338$class_2339;",
                                    "POP",
                                    "ALOAD 0",
                                    "ALOAD 2",
                                    "INVOKEVIRTUAL net/minecraft/class_638.method_23753(Lnet/minecraft/class_2338;)Lnet/minecraft/class_6880;",
                                    "INVOKESTATIC net/superkat/wavify/util/WaterBiomes.isRiver(Lnet/minecraft/class_6880;)Z",
                                    "IFEQ",
                                    "ICONST_1",
                                    "IRETURN",
                                    "IINC",
                                    "GOTO",
                                    "IINC",
                                    "GOTO",
                                    "ICONST_0",
                                    "IRETURN")))
                    .alsoRestingOn("net.superkat.wavify.util.WaterBiomes",
                            new Shape("isRiver", "(Lnet/minecraft/class_6880;)Z", List.of(
                                    "ALOAD 0",
                                    "GETSTATIC net/minecraft/class_6908.field_36511",
                                    "INVOKEINTERFACE net/minecraft/class_6880.method_40220(Lnet/minecraft/class_6862;)Z",
                                    "IFNE",
                                    "ALOAD 0",
                                    "GETSTATIC net/fabricmc/fabric/api/tag/convention/v2/ConventionalBiomeTags.IS_RIVER",
                                    "INVOKEINTERFACE net/minecraft/class_6880.method_40220(Lnet/minecraft/class_6862;)Z",
                                    "IFEQ",
                                    "ICONST_1",
                                    "GOTO>IRETURN",
                                    "ICONST_0",
                                    "IRETURN"))),
            // Read from Atmosfera 2.7.2 (Wildcrest, 2026-12-16). The static start, up to its two maps, each ordered by
            // a key a lambda builds, and the bodies of lambda$static$0 and lambda$static$1, both the translation of
            // the identifier's text, which the order computes again (TranslatedIdOrder). A shape's token does not name
            // the lambda a map is given: that each map has one of those two was read in the jar, not checked here.
            new Patch("AtmosferaKeptOrderMixin", "atmosfera", "dev.hephaestus.atmosfera.AtmosferaConfig", "<clinit>",
                    List.of(new Shape("<clinit>", "()V", List.of(
                            "INVOKESTATIC net/fabricmc/loader/api/FabricLoader.getInstance()Lnet/fabricmc/loader/api/FabricLoader;",
                            "INVOKEINTERFACE net/fabricmc/loader/api/FabricLoader.getConfigDir()Ljava/nio/file/Path;",
                            "LDC atmosfera.json",
                            "INVOKEINTERFACE java/nio/file/Path.resolve(Ljava/lang/String;)Ljava/nio/file/Path;",
                            "PUTSTATIC dev/hephaestus/atmosfera/AtmosferaConfig.CONFIG_PATH",
                            "NEW java/util/TreeMap",
                            "DUP",
                            "INVOKEDYNAMIC apply()Ljava/util/function/Function;",
                            "INVOKESTATIC java/util/Comparator.comparing(Ljava/util/function/Function;)Ljava/util/Comparator;",
                            "INVOKESPECIAL java/util/TreeMap.<init>(Ljava/util/Comparator;)V",
                            "PUTSTATIC dev/hephaestus/atmosfera/AtmosferaConfig.VOLUME_MODIFIERS",
                            "NEW java/util/TreeMap",
                            "DUP",
                            "INVOKEDYNAMIC apply()Ljava/util/function/Function;",
                            "INVOKESTATIC java/util/Comparator.comparing(Ljava/util/function/Function;)Ljava/util/Comparator;",
                            "INVOKESPECIAL java/util/TreeMap.<init>(Ljava/util/Comparator;)V",
                            "PUTSTATIC dev/hephaestus/atmosfera/AtmosferaConfig.SUBTITLE_MODIFIERS")),
                            translatedId("lambda$static$0"), translatedId("lambda$static$1")),
                    "heatsink$keptVolumeOrder",
                    "Atmosfera's volume and subtitle settings, read for each of its sounds each tick, sorted by translations kept")
                    .alsoInjecting("<clinit>", "heatsink$keptSubtitleOrder")
    ).stream().collect(Collectors.toMap(Patch::mixin, Function.identity()));

    /** Atmosfera's sort key: {@code I18n.get(id.toString())}. */
    private static Shape translatedId(String lambda) {
        return new Shape(lambda, "(Lnet/minecraft/class_2960;)Ljava/lang/String;", List.of(
                "ALOAD 0",
                "INVOKEVIRTUAL net/minecraft/class_2960.toString()Ljava/lang/String;",
                "ICONST_0",
                "ANEWARRAY java/lang/Object",
                "INVOKESTATIC net/minecraft/class_1074.method_4662(Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;",
                "ARETURN"));
    }

    public HeatsinkRenderMixinPlugin() {
        // No client handler to set apart: the whole mod is client only.
        super("Heatsink: Render", PATCHES, Set.of());
    }
}
