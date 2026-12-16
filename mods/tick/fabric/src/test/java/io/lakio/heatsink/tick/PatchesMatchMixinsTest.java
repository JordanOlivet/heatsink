package io.lakio.heatsink.tick;

import static java.util.Map.entry;

import io.lakio.heatsink.core.PatchesMatchMixins;
import java.util.Map;

/** Tick's patches against its mixins: the tests are Core's. */
class PatchesMatchMixinsTest extends PatchesMatchMixins {

    PatchesMatchMixinsTest() {
        super("heatsink_tick.mixins.json", "io.lakio.heatsink.tick.mixin", HeatsinkTickMixinPlugin.PATCHES, Map.ofEntries(
                entry("net/minecraft/class_1297", "net/minecraft/world/entity/Entity"),
                entry("net/minecraft/class_1299", "net/minecraft/world/entity/EntityType"),
                entry("net/minecraft/class_2338", "net/minecraft/core/BlockPos"),
                entry("net/minecraft/class_4050", "net/minecraft/world/entity/Pose"),
                entry("net/minecraft/class_1309", "net/minecraft/world/entity/LivingEntity"),
                entry("net/minecraft/class_4048", "net/minecraft/world/entity/EntityDimensions"),
                entry("net/minecraft/class_1304", "net/minecraft/world/entity/EquipmentSlot"),
                entry("net/minecraft/class_1799", "net/minecraft/world/item/ItemStack"),
                entry("net/minecraft/class_1937", "net/minecraft/world/level/Level"),
                entry("net/minecraft/class_2680", "net/minecraft/world/level/block/state/BlockState"),
                entry("net/minecraft/class_1661", "net/minecraft/world/entity/player/Inventory"),
                entry("net/minecraft/class_2371", "net/minecraft/core/NonNullList")));
    }
}
