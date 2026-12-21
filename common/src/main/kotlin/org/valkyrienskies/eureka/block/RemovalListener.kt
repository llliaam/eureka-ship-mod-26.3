package org.valkyrienskies.eureka.block

import net.minecraft.core.BlockPos
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.level.block.state.BlockState

/**
 * A block that is told about every change of its state on the server, like 1.20.1's `Block.onRemove`.
 *
 * Its vanilla replacement, `affectNeighborsAfterRemoval`, only runs when the block itself changes and neighbours are
 * updated. The ship counters (balloons, floaters, anchors, helms) would drift with that.
 */
interface RemovalListener {
    /** Called right before `onPlace` of [newState], which may be the same block with other properties. */
    fun onRemoved(state: BlockState, level: ServerLevel, pos: BlockPos, newState: BlockState)
}
