package io.lakio.heatsink.tick;

import io.lakio.heatsink.core.ShapesFitTargetMods;

/** Tick's shapes against the targeted mods' jars: the test is Core's. */
class ShapesFitTargetModsTest extends ShapesFitTargetMods {

    ShapesFitTargetModsTest() {
        super(HeatsinkTickMixinPlugin.PATCHES.values());
    }
}
