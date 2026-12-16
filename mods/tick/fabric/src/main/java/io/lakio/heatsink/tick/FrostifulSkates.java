package io.lakio.heatsink.tick;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What Frostiful's skating tick is handed for an entity without skates, in place of the block under it, which the
 * tick then reads for nothing (Heatsink R-23).
 */
public final class FrostifulSkates {

    /** A position no entity stands on, told apart from every other by identity. */
    public static final BlockPos NOWHERE = new BlockPos(0, Integer.MIN_VALUE, 0);

    private FrostifulSkates() {
    }

    /**
     * The block at nowhere: any block will do. Without skates, the tick sets skating and the walking penalty to
     * false whatever the block is, and reads it for nothing else.
     */
    public static BlockState nowhere() {
        return Blocks.AIR.defaultBlockState();
    }
}
