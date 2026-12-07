package io.lakio.heatsink.tick;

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
 * Applies each patch of Heatsink: Tick only where it fits (ADR-007): the targeted mod loaded, and its
 * mixin handler still of the shape the patch was written against. A patch that does not fit is left out
 * with a warning, and the game runs as it would without it; one that applies says so in the log.
 */
public final class HeatsinkTickMixinPlugin implements IMixinConfigPlugin {

    private static final Logger LOG = LoggerFactory.getLogger("Heatsink: Tick");

    // Read from Extra Spell Attributes 1.6.0 and apoli 2.12.0-pre.3 (inside Origins 1.13.0-pre.3), the
    // versions Wildcrest ships (2026-12-07). Their names are the game's intermediary ones, as in their jars.
    // Package-private for PatchesMatchMixinsTest, which ties each entry to its mixin.
    static final Map<String, Patch> PATCHES = List.of(
            new Patch("EsaHealthDissolutionMixin", "extraspellattributes", "com.extraspellattributes.mixin.LivingEntityMixin",
                    "getHealthDissolution", "(Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;)V",
                    "net/minecraft/class_1309", "method_6059", "(Lnet/minecraft/class_6880;)Z",
                    "Extra Spell Attributes' dissolution check, on each read of a living entity's health, looks at the effect first"),
            new Patch("ApoliModifyAttributeMixin", "apoli", "io.github.apace100.apoli.mixin.EntityAttributeInstanceMixin",
                    "apoli$modifyAttribute", "(D)D",
                    "io/github/apace100/apoli/component/PowerHolderComponent", "getPowerTypes",
                    "(Lnet/minecraft/class_1297;Ljava/lang/Class;)Ljava/util/List;",
                    "apoli's attribute powers, on each read of an attribute, skipped when none targets the attribute")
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
            LOG.info("{} is not loaded: no patch of its handler {}.{}", patch.modId(), patch.foreignMixin(), patch.method());
            return false;
        }
        ClassNode handlerClass;
        try {
            handlerClass = MixinService.getService().getBytecodeProvider().getClassNode(patch.foreignMixin());
        } catch (ClassNotFoundException | IOException error) {
            LOG.warn("cannot read {} of {}: its patch is left out", patch.foreignMixin(), patch.modId(), error);
            return false;
        }
        if (!patch.fits(handlerClass)) {
            LOG.warn("{} {}: {}.{} no longer has the shape the patch was written against: the patch is left out",
                    patch.modId(), version(patch.modId()), patch.foreignMixin(), patch.method());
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
