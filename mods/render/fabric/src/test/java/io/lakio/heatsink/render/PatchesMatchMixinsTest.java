package io.lakio.heatsink.render;

import io.lakio.heatsink.core.PatchesMatchMixins;
import java.util.Map;

/** Render's patches against its mixins: the tests are Core's. */
class PatchesMatchMixinsTest extends PatchesMatchMixins {

    PatchesMatchMixinsTest() {
        super("heatsink_render.mixins.json", "io.lakio.heatsink.render.mixin", HeatsinkRenderMixinPlugin.PATCHES, Map.of());
    }
}
