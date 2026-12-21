package org.valkyrienskies.eureka.blockentity.renderer

import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.block.ModelBlockRenderer
import net.minecraft.client.renderer.block.dispatch.BlockStateModel
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart
import net.minecraft.client.renderer.rendertype.RenderTypes
import net.minecraft.util.RandomSource
import org.valkyrienskies.eureka.block.ShipHelmBlock
import org.valkyrienskies.eureka.block.WoodType
import java.util.function.Function

// The wheel models belong to no block state: the loader module loads one extra model per wood type
object WheelModels {
    private var getter: (WoodType) -> BlockStateModel? = { throw IllegalStateException("Getter not set") }

    fun submit(matrixStack: PoseStack, state: ShipHelmRenderState, collector: SubmitNodeCollector) {
        val wheel = state.wheel
        val blockState = wheel.blockState
        val block = blockState.block as? ShipHelmBlock ?: return
        val model = getter(block.woodType as WoodType) ?: return
        val seed = blockState.getSeed(wheel.blockPos)

        matrixStack.pushPose()
        // Model isn't centered calculated and need to use 0.625 on y and z 0.25
        matrixStack.translate(-0.5, -0.625, -0.25)

        // Lit and shaded like a block in the world, without ambient occlusion
        collector.submitCustomGeometry(matrixStack, RenderTypes.cutoutMovingBlock()) { pose, buffer ->
            ModelBlockRenderer(false, true, Minecraft.getInstance().blockColors).tesselateBlock(
                { _, _, _, quad, instance -> buffer.putBakedQuad(pose, quad, instance) },
                0f, 0f, 0f, wheel, wheel.blockPos, blockState, model, seed
            )
        }

        state.breakProgress?.let { breaking ->
            val parts = mutableListOf<BlockStateModelPart>()
            model.collectParts(RandomSource.create(seed), parts)
            collector.submitBreakingBlockModel(matrixStack, parts, breaking.progress(), false)
        }

        matrixStack.popPose()
    }

    fun setModelGetter(getter: Function<WoodType, BlockStateModel?>) {
        this.getter = getter::apply
    }
}
