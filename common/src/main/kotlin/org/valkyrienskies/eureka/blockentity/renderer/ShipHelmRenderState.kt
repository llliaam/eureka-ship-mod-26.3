package org.valkyrienskies.eureka.blockentity.renderer

import net.minecraft.client.renderer.block.MovingBlockRenderState
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState

class ShipHelmRenderState : BlockEntityRenderState() {
    /** Yaw rotation of the ship the helm is on, turns the wheel */
    var omegaY = 0.0

    /** The helm's surroundings, for the light and shading of the wheel */
    var wheel = MovingBlockRenderState()
}
