package io.lakio.heatsink.render;

import io.lakio.heatsink.core.PatchesMatchMixins;
import java.util.Map;

/** Render's patches against its mixins: the tests are Core's. */
class PatchesMatchMixinsTest extends PatchesMatchMixins {

    PatchesMatchMixinsTest() {
        super("heatsink_render.mixins.json", "io.lakio.heatsink.render.mixin", HeatsinkRenderMixinPlugin.PATCHES, Map.of(
                "net/minecraft/class_638", "net/minecraft/client/multiplayer/ClientLevel",
                "net/minecraft/class_2338", "net/minecraft/core/BlockPos",
                "net/minecraft/class_6880", "net/minecraft/core/Holder"));
    }
}
