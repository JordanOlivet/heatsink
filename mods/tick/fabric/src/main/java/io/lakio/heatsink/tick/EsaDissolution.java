package io.lakio.heatsink.tick;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;

/** Extra Spell Attributes' dissolution effect, read from its own field (ADR-007: no compile dependency). */
public final class EsaDissolution {

    @SuppressWarnings("rawtypes")
    private static final ForeignField<Holder> EFFECT =
            new ForeignField<>("com.extraspellattributes.ReabsorptionInit", "DISSOLUTIONEFFECT", Holder.class);

    private EsaDissolution() {
    }

    /** The effect's holder, or null while Extra Spell Attributes has not set it or when it cannot be read. */
    @SuppressWarnings("unchecked")
    public static Holder<MobEffect> effect() {
        return EFFECT.get(EsaDissolution.class.getClassLoader());
    }
}
