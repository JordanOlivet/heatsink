package io.lakio.heatsink.render;

import io.lakio.heatsink.core.PatchesMatchMixins;
import java.util.Map;

/** Render's patches against its mixins: the tests are Core's. */
class PatchesMatchMixinsTest extends PatchesMatchMixins {

    PatchesMatchMixinsTest() {
        super("heatsink_render.mixins.json", "io.lakio.heatsink.render.mixin", HeatsinkRenderMixinPlugin.PATCHES, Map.ofEntries(
                Map.entry("net/minecraft/class_638", "net/minecraft/client/multiplayer/ClientLevel"),
                Map.entry("net/minecraft/class_2338", "net/minecraft/core/BlockPos"),
                Map.entry("net/minecraft/class_6880", "net/minecraft/core/Holder"),
                Map.entry("net/minecraft/class_1087", "net/minecraft/client/resources/model/BakedModel"),
                Map.entry("net/minecraft/class_1091", "net/minecraft/client/resources/model/ModelResourceLocation"),
                Map.entry("net/minecraft/class_1092", "net/minecraft/client/resources/model/ModelManager"),
                Map.entry("net/minecraft/class_1799", "net/minecraft/world/item/ItemStack"),
                Map.entry("net/minecraft/class_811", "net/minecraft/world/item/ItemDisplayContext"),
                Map.entry("net/minecraft/class_4587", "com/mojang/blaze3d/vertex/PoseStack"),
                Map.entry("net/minecraft/class_4597", "net/minecraft/client/renderer/MultiBufferSource"),
                Map.entry("net/minecraft/class_746", "net/minecraft/client/player/LocalPlayer")));
    }
}
