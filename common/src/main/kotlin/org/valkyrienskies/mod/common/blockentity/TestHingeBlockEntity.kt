package org.valkyrienskies.mod.common.blockentity

import org.valkyrienskies.core.api.util.GameTickOnly
import org.valkyrienskies.mod.util.toCompoundTag
import org.valkyrienskies.mod.util.putAllFrom
import net.minecraft.world.level.storage.ValueOutput
import net.minecraft.world.level.storage.ValueInput
import net.minecraft.core.BlockPos
import net.minecraft.nbt.CompoundTag
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import org.valkyrienskies.core.api.util.PhysTickOnly
import org.valkyrienskies.core.internal.joints.VSJointId
import org.valkyrienskies.core.internal.joints.VSJointPose
import org.valkyrienskies.core.internal.joints.VSRevoluteJoint
import org.valkyrienskies.mod.common.ValkyrienSkiesMod
import org.valkyrienskies.mod.common.dimensionId
import org.valkyrienskies.mod.util.getQuatd
import org.valkyrienskies.mod.util.getVector3d
import org.valkyrienskies.mod.util.putQuatd
import org.valkyrienskies.mod.util.putVector3d

@OptIn(PhysTickOnly::class)
class TestHingeBlockEntity(blockPos: BlockPos, blockState: BlockState) : BlockEntity(
    ValkyrienSkiesMod.TEST_HINGE_BLOCK_ENTITY_TYPE, blockPos, blockState
) {
    var otherHingePos: BlockPos? = null
    @Volatile
    var constraintId: VSJointId? = null

    var hingeConstraint: VSRevoluteJoint? = null

    private var makeConstraint = false

    override fun saveAdditional(output: ValueOutput) {
        val h = hingeConstraint ?: return
        val tag = CompoundTag()

        tag.putLong("shipId0", h.shipId0 ?: -1)
        tag.putLong("shipId1", h.shipId1 ?: -1)
        tag.putVector3d("pos0", h.pose0.pos)
        tag.putVector3d("pos1", h.pose1.pos)
        tag.putQuatd("rot0", h.pose0.rot)
        tag.putQuatd("rot1", h.pose1.rot)
        output.putAllFrom(tag)
    }

    override fun loadAdditional(input: ValueInput) {
        val tag = input.toCompoundTag()
        hingeConstraint = VSRevoluteJoint(
            tag.getLongOr("shipId0", 0L), VSJointPose(tag.getVector3d("pos0") ?: return, tag.getQuatd("rot0") ?: return),
            tag.getLongOr("shipId1", 0L), VSJointPose(tag.getVector3d("pos1") ?: return, tag.getQuatd("rot1") ?: return),
            maxForceTorque = null, driveFreeSpin = true
        )
        makeConstraint = true
    }

    // Runs when the block is removed, while this block entity still exists
    @OptIn(GameTickOnly::class)
    override fun preRemoveSideEffects(pos: BlockPos, state: BlockState) {
        (level as? ServerLevel)?.let { level ->
            constraintId?.let { ValkyrienSkiesMod.getOrCreateGTPA(level.dimensionId).removeJoint(it) }
        }
        super.preRemoveSideEffects(pos, state)
    }

    fun tick() {
        if (!makeConstraint) return
        if (level !is ServerLevel) return
        makeConstraint = false

        val level = level as ServerLevel
        ValkyrienSkiesMod.getOrCreateGTPA(level.dimensionId).addJoint(hingeConstraint!!, 4) {
            constraintId = it
        }
    }
}

