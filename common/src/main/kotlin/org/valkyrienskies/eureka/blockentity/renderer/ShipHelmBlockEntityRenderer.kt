package org.valkyrienskies.eureka.blockentity.renderer

import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.block.MovingBlockRenderState
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider
import net.minecraft.client.renderer.feature.ModelFeatureRenderer
import net.minecraft.client.renderer.state.level.CameraRenderState
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.world.phys.Vec3
import org.joml.AxisAngle4f
import org.joml.Quaternionf
import org.valkyrienskies.eureka.blockentity.ShipHelmBlockEntity
import org.valkyrienskies.mod.common.getShipManagingPos

class ShipHelmBlockEntityRenderer(val ctx: BlockEntityRendererProvider.Context) :
    BlockEntityRenderer<ShipHelmBlockEntity, ShipHelmRenderState> {

    override fun createRenderState() = ShipHelmRenderState()

    override fun extractRenderState(
        blockEntity: ShipHelmBlockEntity,
        state: ShipHelmRenderState,
        partialTicks: Float,
        cameraPosition: Vec3,
        breakProgress: ModelFeatureRenderer.CrumblingOverlay?
    ) {
        super.extractRenderState(blockEntity, state, partialTicks, cameraPosition, breakProgress)
        val pos = blockEntity.blockPos
        val level = blockEntity.level as? ClientLevel
        state.omegaY = level?.getShipManagingPos(pos)?.omega?.y() ?: 0.0
        state.wheel = MovingBlockRenderState().apply {
            randomSeedPos = pos
            blockPos = pos
            // Without a level there is no wheel
            if (level != null) {
                blockState = blockEntity.blockState
                biome = level.getBiome(pos)
                cardinalLighting = level.cardinalLighting()
                lightEngine = level.lightEngine
            }
        }
    }

    override fun submit(
        state: ShipHelmRenderState,
        matrixStack: PoseStack,
        collector: SubmitNodeCollector,
        camera: CameraRenderState
    ) {
        val facing = state.wheel.blockState.getOptionalValue(BlockStateProperties.HORIZONTAL_FACING).orElse(null) ?: return

        matrixStack.pushPose()
        // Wheel offset of the base
        matrixStack.translate(0.5, 0.60, 0.5)
        // Rotate wheel towards the direction its facing
        matrixStack.rotate(
            Quaternionf(AxisAngle4f((-facing.toYRot() * Math.PI / 180.0).toFloat(), 0.0f, 1.0f, 0.0f))
        )
        // Add offset of the base based of rotation
        matrixStack.translate(0.0, 0.0, 0.19)
        // Rotate the wheel based of the ship omega
        matrixStack.rotate(
            Quaternionf(AxisAngle4f((state.omegaY / 20f * Math.PI.toFloat()).toFloat(), 0.0f, 0.0f, 1.0f))
        )
        // Render the wheel
        WheelModels.submit(matrixStack, state, collector)

        matrixStack.popPose()
    }
}
