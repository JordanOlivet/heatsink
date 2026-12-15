package io.lakio.heatsink.render;

import io.lakio.heatsink.core.ShapesFitTargetMods;

/** Render's shapes against the targeted mods' jars: the test is Core's. */
class ShapesFitTargetModsTest extends ShapesFitTargetMods {

    ShapesFitTargetModsTest() {
        super(HeatsinkRenderMixinPlugin.PATCHES.values());
    }
}
