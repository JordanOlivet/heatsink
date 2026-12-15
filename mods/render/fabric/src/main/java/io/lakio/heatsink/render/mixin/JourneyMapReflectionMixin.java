package io.lakio.heatsink.render.mixin;

import io.lakio.heatsink.render.ClassLookups;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * JourneyMap tells an object's class by name with {@code Class.forName}: its radar asks, for each entity
 * drawn, whether it is a Cobblemon or a Pixelmon creature, and the absent mod's class throws an exception
 * every time. The lookups' answers are kept instead (ADR-007: applied only while {@code isInstanceOf} makes
 * that call); the method's loop, and its {@code false} on the first absent class, stay as they are.
 *
 * <p>{@code Class.forName(String)} uses its caller's class loader: on Fabric, JourneyMap's and Heatsink's
 * classes share one, Knot's, so this class's loader stands for it.
 */
@Pseudo
@Mixin(targets = "journeymap.common.util.ReflectionHelper", remap = false)
abstract class JourneyMapReflectionMixin {

    @Redirect(method = "isInstanceOf(Ljava/lang/Object;[Ljava/lang/String;)Z", require = 0,
            at = @At(value = "INVOKE", target = "Ljava/lang/Class;forName(Ljava/lang/String;)Ljava/lang/Class;"))
    private static Class<?> heatsink$keptLookup(String name) throws ClassNotFoundException {
        return ClassLookups.forName(name, true, ClassLookups.class.getClassLoader());
    }
}
