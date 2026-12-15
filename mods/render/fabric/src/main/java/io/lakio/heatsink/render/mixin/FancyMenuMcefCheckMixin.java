package io.lakio.heatsink.render.mixin;

import io.lakio.heatsink.render.ClassLookups;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * FancyMenu checks each client tick whether MCEF is there with {@code Class.forName}; without MCEF every
 * check builds and throws an exception. The lookup's answer is kept instead (ADR-007: applied only while
 * {@code isMCEFLoaded} makes that call). FancyMenu's own check of its MCEF failure flag still runs first.
 */
@Pseudo
@Mixin(targets = "de.keksuccino.fancymenu.util.mcef.MCEFUtil", remap = false)
abstract class FancyMenuMcefCheckMixin {

    @Redirect(method = "isMCEFLoaded()Z", require = 0,
            at = @At(value = "INVOKE", target = "Ljava/lang/Class;forName(Ljava/lang/String;ZLjava/lang/ClassLoader;)Ljava/lang/Class;"))
    private static Class<?> heatsink$keptLookup(String name, boolean initialize, ClassLoader loader)
            throws ClassNotFoundException {
        return ClassLookups.forName(name, initialize, loader);
    }
}
