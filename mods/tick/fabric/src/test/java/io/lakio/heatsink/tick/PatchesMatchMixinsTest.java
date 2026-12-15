package io.lakio.heatsink.tick;

import io.lakio.heatsink.core.PatchesMatchMixins;
import java.util.Map;

/** Tick's patches against its mixins: the tests are Core's. */
class PatchesMatchMixinsTest extends PatchesMatchMixins {

    PatchesMatchMixinsTest() {
        super("heatsink_tick.mixins.json", "io.lakio.heatsink.tick.mixin", HeatsinkTickMixinPlugin.PATCHES, Map.of(
                "net/minecraft/class_1297", "net/minecraft/world/entity/Entity",
                "net/minecraft/class_1299", "net/minecraft/world/entity/EntityType",
                "net/minecraft/class_2338", "net/minecraft/core/BlockPos",
                "net/minecraft/class_4050", "net/minecraft/world/entity/Pose",
                "net/minecraft/class_1309", "net/minecraft/world/entity/LivingEntity",
                "net/minecraft/class_4048", "net/minecraft/world/entity/EntityDimensions"));
    }
}
