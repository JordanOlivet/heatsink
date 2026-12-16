package io.lakio.heatsink.render;

import io.lakio.heatsink.core.PatchesMatchMixins;
import java.util.Map;

/** Render's patches against its mixins: the tests are Core's. */
class PatchesMatchMixinsTest extends PatchesMatchMixins {

    PatchesMatchMixinsTest() {
        super("heatsink_render.mixins.json", "io.lakio.heatsink.render.mixin", HeatsinkRenderMixinPlugin.PATCHES, Map.of(
                "net/minecraft/class_638", "net/minecraft/client/multiplayer/ClientLevel",
                "net/minecraft/class_2338", "net/minecraft/core/BlockPos",
                "net/minecraft/class_6880", "net/minecraft/core/Holder",
                "net/minecraft/class_1087", "net/minecraft/client/resources/model/BakedModel",
                "net/minecraft/class_1091", "net/minecraft/client/resources/model/ModelResourceLocation",
                "net/minecraft/class_1092", "net/minecraft/client/resources/model/ModelManager",
                "net/minecraft/class_1799", "net/minecraft/world/item/ItemStack",
                "net/minecraft/class_811", "net/minecraft/world/item/ItemDisplayContext",
                "net/minecraft/class_4587", "com/mojang/blaze3d/vertex/PoseStack",
                "net/minecraft/class_4597", "net/minecraft/client/renderer/MultiBufferSource"));
    }
}
