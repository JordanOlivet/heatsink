package io.lakio.heatsink.tick.mixin;

import io.lakio.heatsink.tick.AccessoriesSlotsCheck;
import io.lakio.heatsink.tick.SlotsCheckYes;
import java.util.UUID;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Accessories checks an entity's slots on each question asked of its accessories, often hundreds a frame: a key
 * boxed from the entity's UUID and hash, then a read of a Guava cache that keeps only yes, 30 s after its last
 * read, until the mod empties it. A yes is kept on the entity's capability for 50 ms ({@link SlotsCheckYes}), with
 * that key and the count of the emptyings; a no is never kept, so the mod's own check runs and sets the slots up
 * again (Heatsink R-23; ADR-007: applied only while the check, its cache and its emptying keep their shape).
 */
@Pseudo
@Mixin(targets = "io.wispforest.accessories.impl.AccessoriesCapabilityImpl", remap = false)
abstract class AccessoriesKeptSlotsCheckMixin {

    private static final String GET_HOLDER = "getHolder()Lio/wispforest/accessories/api/AccessoriesHolder;";
    private static final String CLEAR = "clearValidationCache(Z)V";

    @Shadow
    @Final
    private LivingEntity entity;

    // The capability lives as long as its entity (ADR-019: a field of the object asked).
    @Unique
    private SlotsCheckYes heatsink$yes;

    // Not required (ADR-010): the plugin checks in postApply that the three landed. The capability and the holder are
    // Accessories' classes, taken as Object (@Coerce): Heatsink does not compile against the mod.
    @Redirect(method = GET_HOLDER, require = 0, at = @At(value = "INVOKE",
            target = "Lio/wispforest/accessories/impl/AccessoriesCapabilityImpl;isEntitySlotsValid(Lio/wispforest/accessories/impl/AccessoriesHolderImpl;)Z"))
    private boolean heatsink$keptSlotsCheck(@Coerce Object capability, @Coerce Object holder) {
        // Read before the mod answers: an emptying that comes during its answer makes this yes stale.
        int epoch = AccessoriesSlotsCheck.epoch();
        UUID uuid = entity.getUUID();
        int hash = entity.hashCode();
        long now = System.nanoTime();
        SlotsCheckYes yes = heatsink$yes;
        if (yes != null && yes.holds(uuid, hash, now, epoch)) {
            if (AccessoriesSlotsCheck.VERIFY) {
                AccessoriesSlotsCheck.compare(AccessoriesSlotsCheck.own(capability, holder));
            }
            return true;
        }
        boolean valid = AccessoriesSlotsCheck.own(capability, holder);
        heatsink$yes = valid ? new SlotsCheckYes(uuid, hash, now, epoch) : null;
        return valid;
    }

    @Inject(method = CLEAR, at = @At("HEAD"), require = 0)
    private static void heatsink$clearing(boolean client, CallbackInfo info) {
        AccessoriesSlotsCheck.cleared();
    }

    @Inject(method = CLEAR, require = 0, at = @At(value = "INVOKE", target = "Lcom/google/common/cache/Cache;invalidateAll()V", shift = At.Shift.AFTER))
    private static void heatsink$cleared(boolean client, CallbackInfo info) {
        AccessoriesSlotsCheck.cleared();
    }
}
