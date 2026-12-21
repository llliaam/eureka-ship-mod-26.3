package org.valkyrienskies.mod.common.assembly

import it.unimi.dsi.fastutil.longs.LongArrayList
import it.unimi.dsi.fastutil.longs.LongOpenHashSet
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.material.FluidState
import net.minecraft.world.level.material.Fluids

/**
 * Not part of the original mod. Assembling something that stands in water used to leave a hole in the water with the
 * shape of the ship. This finds the positions that have to become water so that the water looks like the ship was never
 * there: the assembled blocks below the water surface, and the air they kept dry (the inside of a hull).
 */
object AssemblyWaterFill {

    /**
     * @param blocks the blocks that will be removed from the world, all within [min] and [max]
     * @return positions that should be water sources after the blocks are removed
     */
    fun findWaterToRestore(level: BlockGetter, blocks: Set<BlockPos>, min: BlockPos, max: BlockPos): List<BlockPos> {
        val removed = LongOpenHashSet(blocks.size)
        blocks.forEach { removed.add(it.asLong()) }
        val restored = LongOpenHashSet()

        // From top to bottom, because water also reaches a layer from the one above
        blocks.groupBy { it.y }.toSortedMap(reverseOrder()).values.forEach { layer ->
            val visited = LongOpenHashSet()
            for (start in layer) {
                if (visited.add(start.asLong())) {
                    restoreArea(level, start, min, max, removed, visited, restored)
                }
            }
        }
        return restored.map(BlockPos::of)
    }

    /**
     * Handles all positions of one layer that are connected to [start] once the blocks are removed. Without open air at
     * the edge, water would fill the whole area, so all of it is restored. Otherwise it would be a spill (for example a
     * waterlogged block in the air, or a building on the shore), so only blocks that held water next to other water are.
     */
    private fun restoreArea(
        level: BlockGetter, start: BlockPos, min: BlockPos, max: BlockPos,
        removed: LongOpenHashSet, visited: LongOpenHashSet, restored: LongOpenHashSet
    ) {
        val area = LongArrayList()
        val heldWater = LongArrayList()
        area.add(start.asLong())
        var touchesWater = false
        var open = false

        var index = 0
        while (index < area.size) {
            val pos = BlockPos.of(area.getLong(index++))
            val above = pos.above()
            var besideWater = restored.contains(above.asLong()) || isWaterOutsideShip(level, above, removed)

            for (direction in Direction.Plane.HORIZONTAL) {
                val next = pos.relative(direction)
                val nextKey = next.asLong()
                if (removed.contains(nextKey)) {
                    if (visited.add(nextKey)) area.add(nextKey)
                    continue
                }
                val state = level.getBlockState(next)
                if (isSourceWater(state.fluidState)) {
                    besideWater = true
                } else if (isEmpty(state)) {
                    if (next.x in min.x..max.x && next.z in min.z..max.z) {
                        if (visited.add(nextKey)) area.add(nextKey)
                    } else if (state.isAir) {
                        open = true
                    }
                }
            }

            if (besideWater) {
                touchesWater = true
                if (removed.contains(pos.asLong()) && isSourceWater(level.getFluidState(pos))) heldWater.add(pos.asLong())
            }
        }

        if (touchesWater) restored.addAll(if (open) heldWater else area)
    }

    private fun isWaterOutsideShip(level: BlockGetter, pos: BlockPos, removed: LongOpenHashSet) =
        !removed.contains(pos.asLong()) && isSourceWater(level.getFluidState(pos))

    private fun isSourceWater(fluid: FluidState) = fluid.`is`(Fluids.WATER) && fluid.isSource

    /** Air or flowing water, which is what is left of a sea that was disturbed before */
    private fun isEmpty(state: BlockState) = state.isAir || (state.liquid() && state.fluidState.`is`(Fluids.FLOWING_WATER))
}
