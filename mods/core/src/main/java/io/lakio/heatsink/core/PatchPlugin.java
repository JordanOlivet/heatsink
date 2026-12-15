package io.lakio.heatsink.core;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.service.MixinService;

/**
 * A Heatsink mod's mixin plugin: it applies each of the mod's patches only where it fits (ADR-007): the targeted
 * mod loaded, and its mixin handler, or its own method, still of the shape the patch was written against. A patch
 * that does not fit is left out with a warning, and the game runs as it would without it; one that applies says so
 * in the log. The mod's own plugin extends it with the table of its patches.
 */
public abstract class PatchPlugin implements IMixinConfigPlugin {

    private final Logger log;
    private final Map<String, Patch> patches;
    private final Set<String> clientHandlers;
    private String mixinPackage = "";

    /**
     * @param modName the mod's name, its lines' in the log
     * @param patches the mod's patches, by their mixin's simple class name
     * @param clientHandlers the mixins of the patches whose handler the targeted mod merges on the client only:
     *     nothing to patch on a dedicated server
     */
    protected PatchPlugin(String modName, Map<String, Patch> patches, Set<String> clientHandlers) {
        this.log = LoggerFactory.getLogger(modName);
        this.patches = patches;
        this.clientHandlers = clientHandlers;
    }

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
        Patch patch = patches.get(mixinClassName.substring(mixinPackage.length()));
        if (patch == null) {
            log.warn("no patch declared for the mixin {}: left out", mixinClassName);
            return false;
        }
        if (!FabricLoader.getInstance().isModLoaded(patch.modId())) {
            log.info("{} is not loaded: no patch of {}.{}", patch.modId(), patch.foreignMixin(), patch.handler());
            return false;
        }
        if (clientHandlers.contains(patch.mixin()) && FabricLoader.getInstance().getEnvironmentType() != EnvType.CLIENT) {
            log.info("{}.{} is a client handler, not merged on a dedicated server: no patch of it", patch.foreignMixin(), patch.handler());
            return false;
        }
        ClassNode handlerClass;
        try {
            handlerClass = MixinService.getService().getBytecodeProvider().getClassNode(patch.foreignMixin());
        } catch (ClassNotFoundException | IOException error) {
            log.warn("cannot read {} of {}: its patch is left out", patch.foreignMixin(), patch.modId(), error);
            return false;
        }
        if (!patch.fits(handlerClass)) {
            log.warn("{} {}: {}.{} no longer has the shape the patch was written against: the patch is left out",
                    patch.modId(), version(patch.modId()), patch.foreignMixin(), patch.handler());
            return false;
        }
        for (String other : patch.elsewhere().keySet()) {
            ClassNode otherClass;
            try {
                otherClass = MixinService.getService().getBytecodeProvider().getClassNode(other);
            } catch (ClassNotFoundException | IOException error) {
                log.warn("cannot read {} of {}, which the patch of {}.{} rests on: the patch is left out",
                        other, patch.modId(), patch.foreignMixin(), patch.handler(), error);
                return false;
            }
            if (!patch.fitsElsewhere(other, otherClass)) {
                log.warn("{} {}: {} no longer has the methods the patch of {}.{} rests on: the patch is left out",
                        patch.modId(), version(patch.modId()), other, patch.foreignMixin(), patch.handler());
                return false;
            }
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
        Patch patch = patches.get(mixinClassName.substring(mixinPackage.length()));
        // The injector is not required (require = 0): when the other mod's handler was not merged (another mod
        // cancelled its mixin), or its method no longer has the call, nothing calls it, and the game starts as
        // it would without the patch.
        if (handlerCallsInjector(targetClass, patch)) {
            log.info("patched {} {}: {}", patch.modId(), version(patch.modId()), patch.what());
            for (Patch.Landing other : patch.others()) {
                if (!lands(targetClass, patch, other)) {
                    log.warn("{} {}: the patch's injector {} did not land in {} of {}: that part runs the mod's own code",
                            patch.modId(), version(patch.modId()), other.injector(), other.handler(), targetClassName);
                }
            }
        } else {
            log.warn("{} {}: the patch's injector did not land in {} of {} (the method missing, or another mod changed it): the patch did not apply",
                    patch.modId(), version(patch.modId()), patch.handler(), targetClassName);
        }
    }

    /** Whether the patched method calls the patch's injector: the mod's own method, or its merged handler,
     * whose name ends with $ and the handler's, as Mixin merges it (for instance
     * handler$hga000$extraspellattributes$getHealthDissolution, modifyReturnValue$bgi000$apoli$modifyAttribute),
     * or with $, the mod's id, $ and the handler's name without its own "id_" prefix, which Mixin drops
     * (BCLib's bclib_updateFeatureSeed merges as modify$cfd000$bclib$updateFeatureSeed). */
    static boolean handlerCallsInjector(ClassNode targetClass, Patch patch) {
        return calls(targetClass, patch.modId(), patch.handler(), patch.handlerDescriptor(), patch.injector());
    }

    private static boolean calls(ClassNode targetClass, String modId, String handler, String descriptor, String injector) {
        String mergedSuffix = "$" + handler;
        String idPrefix = modId + "_";
        String strippedSuffix = handler.startsWith(idPrefix) ? "$" + modId + "$" + handler.substring(idPrefix.length()) : mergedSuffix;
        for (MethodNode method : targetClass.methods) {
            boolean patched = method.name.equals(handler) || method.name.endsWith(mergedSuffix) || method.name.endsWith(strippedSuffix);
            if (patched && method.desc.equals(descriptor)) {
                for (AbstractInsnNode instruction : method.instructions) {
                    if (instruction instanceof MethodInsnNode call && call.name.contains(injector)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** Whether one of the patch's injectors is called by the method it is made in. */
    static boolean lands(ClassNode targetClass, Patch patch, Patch.Landing landing) {
        return calls(targetClass, patch.modId(), landing.handler(), patch.shapeOf(landing.handler()).descriptor(), landing.injector());
    }

    private static String version(String modId) {
        return FabricLoader.getInstance().getModContainer(modId)
                .map(mod -> mod.getMetadata().getVersion().getFriendlyString())
                .orElse("(not loaded)");
    }
}
