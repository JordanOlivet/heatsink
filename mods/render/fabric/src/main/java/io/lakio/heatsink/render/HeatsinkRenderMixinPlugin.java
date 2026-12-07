package io.lakio.heatsink.render;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.service.MixinService;

/**
 * Applies each patch of Heatsink: Render only where it fits (ADR-007): the targeted mod loaded, and its
 * method still of the shape the patch was written against. A patch that does not fit is left out with a
 * warning, and the game starts as it would without it; one that applies says so in the log.
 */
public final class HeatsinkRenderMixinPlugin implements IMixinConfigPlugin {

    private static final Logger LOG = LoggerFactory.getLogger("Heatsink: Render");

    private static final String FOR_NAME_WITH_LOADER = "(Ljava/lang/String;ZLjava/lang/ClassLoader;)Ljava/lang/Class;";
    private static final String FOR_NAME = "(Ljava/lang/String;)Ljava/lang/Class;";

    // Read from FancyMenu 3.8.1 and JourneyMap 6.0.0-beta.66, the versions Wildcrest ships (2026-12-07).
    // Package-private for PatchesMatchMixinsTest, which ties each entry to its mixin.
    static final Map<String, Patch> PATCHES = List.of(
            new Patch("FancyMenuMcefCheckMixin", "fancymenu", "isMCEFLoaded", "()Z",
                    "java/lang/Class", "forName", FOR_NAME_WITH_LOADER,
                    "FancyMenu's check for MCEF, each client tick, answered from the kept lookup"),
            new Patch("JourneyMapReflectionMixin", "journeymap", "isInstanceOf", "(Ljava/lang/Object;[Ljava/lang/String;)Z",
                    "java/lang/Class", "forName", FOR_NAME,
                    "JourneyMap's class checks, such as the radar's Pokemon check for each entity, answered from the kept lookups")
    ).stream().collect(Collectors.toMap(Patch::mixin, Function.identity()));

    private String mixinPackage = "";

    @Override
    public void onLoad(String mixinPackage) {
        this.mixinPackage = mixinPackage + ".";
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        Patch patch = PATCHES.get(mixinClassName.substring(mixinPackage.length()));
        if (patch == null) {
            LOG.warn("no patch declared for the mixin {}: left out", mixinClassName);
            return false;
        }
        if (!FabricLoader.getInstance().isModLoaded(patch.modId())) {
            LOG.info("{} is not loaded: no patch of {}", patch.modId(), targetClassName);
            return false;
        }
        ClassNode target;
        try {
            target = MixinService.getService().getBytecodeProvider().getClassNode(targetClassName);
        } catch (ClassNotFoundException | IOException error) {
            LOG.warn("cannot read {} of {}: its patch is left out", targetClassName, patch.modId(), error);
            return false;
        }
        if (!patch.fits(target)) {
            LOG.warn("{} {}: {}.{} no longer has the shape the patch was written against: the patch is left out",
                    patch.modId(), version(patch.modId()), targetClassName, patch.method());
            return false;
        }
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        Patch patch = PATCHES.get(mixinClassName.substring(mixinPackage.length()));
        LOG.info("patched {} {}: {}", patch.modId(), version(patch.modId()), patch.what());
    }

    private static String version(String modId) {
        return FabricLoader.getInstance().getModContainer(modId)
                .map(mod -> mod.getMetadata().getVersion().getFriendlyString())
                .orElse("(not loaded)");
    }
}
