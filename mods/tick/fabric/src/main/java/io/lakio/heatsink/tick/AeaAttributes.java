package io.lakio.heatsink.tick;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * AdditionalEntityAttributes' size attributes and its own two computations, reached by name once, when the class
 * loads (ADR-007: no compile dependency; ADR-019: nothing by name on a hot path). The attributes are read after
 * the mod registered them: the class loads at the first tick of an entity.
 */
public final class AeaAttributes {

    private static final Logger LOG = LoggerFactory.getLogger("Heatsink: Tick");

    public static final Holder<Attribute> WIDTH;
    public static final Holder<Attribute> HEIGHT;
    public static final Holder<Attribute> HITBOX_SCALE;
    public static final Holder<Attribute> HITBOX_WIDTH;
    public static final Holder<Attribute> HITBOX_HEIGHT;
    /** Whether the five attributes were read: without them the mod's own computation answers. */
    public static final boolean READ;
    /** (LivingEntity, double) double: the mod's own getHitboxWidth and getHitboxHeight. */
    private static final MethodHandle OWN_WIDTH;
    private static final MethodHandle OWN_HEIGHT;

    static {
        Holder<Attribute>[] read = attributes("WIDTH", "HEIGHT", "HITBOX_SCALE", "HITBOX_WIDTH", "HITBOX_HEIGHT");
        READ = read != null;
        WIDTH = READ ? read[0] : null;
        HEIGHT = READ ? read[1] : null;
        HITBOX_SCALE = READ ? read[2] : null;
        HITBOX_WIDTH = READ ? read[3] : null;
        HITBOX_HEIGHT = READ ? read[4] : null;
        MethodHandle ownWidth = null;
        MethodHandle ownHeight = null;
        try {
            Class<?> support = Class.forName("de.dafuqs.additionalentityattributes.Support", false, AeaAttributes.class.getClassLoader());
            MethodType size = MethodType.methodType(double.class, LivingEntity.class, double.class);
            ownWidth = MethodHandles.publicLookup().findStatic(support, "getHitboxWidth", size);
            ownHeight = MethodHandles.publicLookup().findStatic(support, "getHitboxHeight", size);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            LOG.error("cannot reach AdditionalEntityAttributes' own hitbox sizes, though their shape fits: an entity"
                    + " whose attributes cannot be kept fails on its first size", error);
        }
        OWN_WIDTH = ownWidth;
        OWN_HEIGHT = ownHeight;
    }

    private AeaAttributes() {
    }

    @SuppressWarnings("unchecked")
    private static Holder<Attribute>[] attributes(String... names) {
        try {
            Class<?> registry = Class.forName("de.dafuqs.additionalentityattributes.AdditionalEntityAttributes", true,
                    AeaAttributes.class.getClassLoader());
            Holder<Attribute>[] holders = new Holder[names.length];
            for (int index = 0; index < names.length; index++) {
                holders[index] = (Holder<Attribute>) registry.getField(names[index]).get(null);
                if (holders[index] == null) {
                    LOG.warn("AdditionalEntityAttributes' {} is not registered yet: its own hitbox sizes are kept", names[index]);
                    return null;
                }
            }
            return holders;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            LOG.warn("cannot read AdditionalEntityAttributes' size attributes: its own hitbox sizes are kept", error);
            return null;
        }
    }

    /** The mod's own width, for the entity whose attributes are not kept. */
    public static double ownWidth(LivingEntity entity, double base) {
        return own(OWN_WIDTH, entity, base);
    }

    /** The mod's own height. */
    public static double ownHeight(LivingEntity entity, double base) {
        return own(OWN_HEIGHT, entity, base);
    }

    private static double own(MethodHandle size, LivingEntity entity, double base) {
        if (size == null) {
            throw new IllegalStateException("AdditionalEntityAttributes' hitbox size has the shape the patch was written against but"
                    + " could not be reached: report this to Heatsink; without Heatsink: Tick the game runs as it did");
        }
        try {
            return (double) size.invokeExact(entity, base);
        } catch (RuntimeException | Error thrown) {
            throw thrown;
        } catch (Throwable impossible) {
            throw new IllegalStateException("AdditionalEntityAttributes' hitbox size declares no checked exception", impossible);
        }
    }
}
