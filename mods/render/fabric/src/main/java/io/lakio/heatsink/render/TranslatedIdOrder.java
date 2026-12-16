package io.lakio.heatsink.render;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.locale.Language;
import net.minecraft.resources.ResourceLocation;

/**
 * Atmosfera's order of its sound settings: by each sound's identifier, translated in the game's language. The texts
 * are kept on the render thread, which asks the order for each sound it plays, until the language changes.
 */
public final class TranslatedIdOrder extends KeptTextOrder<ResourceLocation> {

    @Override
    protected boolean onKeepingThread() {
        return RenderSystem.isOnRenderThread();
    }

    // I18n translates with its own language, which the language manager sets at each reload together with Language's
    // instance, the stamp; a language's translations do not change.
    @Override
    protected Object stamp() {
        return Language.getInstance();
    }

    @Override
    protected String text(ResourceLocation id) {
        return I18n.get(id.toString());
    }
}
