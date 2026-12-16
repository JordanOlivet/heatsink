package io.lakio.heatsink.render.mixin;

import com.bawnorton.mixinsquared.TargetHandler;
import com.mojang.blaze3d.systems.RenderSystem;
import io.lakio.heatsink.render.StampedMemo;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.client.resources.model.ModelResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Cobblemon draws its Poke Balls, Pokedexes, TMs and wearables in a menu with a 2D model, which its handler merged
 * into {@code ItemRenderer.render} asks of the model manager on each draw, then once more when it draws with it.
 * Under ModernFix's dynamic resources that model is baked on each request and not kept. It is kept here, on the item
 * renderer, by its location, until the model manager reloads: the missing model, baked again at each reload, is the
 * stamp. A kept model is the one a new bake would give; Cobblemon only tests it against the model it was given and
 * draws with it (ADR-007: applied while the handler makes that call). Applied after Cobblemon's mixin (priority).
 */
@Mixin(value = ItemRenderer.class, priority = 1500)
abstract class CobblemonKeptItemModelMixin {

    // The item renderer's own models, which die with it (ADR-019); the render thread's alone. After a reload the last
    // reload's models stay until Cobblemon's next 2D model is drawn: a few dozen models at most (ADR-021).
    @Unique
    private final StampedMemo<ModelResourceLocation, BakedModel> heatsink$models2d = new StampedMemo<>();

    @TargetHandler(mixin = "com.cobblemon.mod.common.mixin.client.ItemRendererMixin", name = "cobblemon$overrideItemModel")
    // Not required (ADR-008, ADR-020): the plugin checks in postApply that it landed in the handler, and says so.
    @Redirect(method = "@MixinSquared:Handler",
            at = @At(value = "INVOKE", remap = false,
                    target = "Lnet/minecraft/class_1092;method_4742(Lnet/minecraft/class_1091;)Lnet/minecraft/class_1087;"),
            require = 0)
    private BakedModel heatsink$keptModel(ModelManager manager, ModelResourceLocation location) {
        if (!RenderSystem.isOnRenderThread()) {
            return manager.getModel(location);
        }
        BakedModel kept = heatsink$models2d.get(manager.getMissingModel(), location);
        if (kept == null) {
            kept = manager.getModel(location);
            heatsink$models2d.put(location, kept);
        }
        return kept;
    }
}
