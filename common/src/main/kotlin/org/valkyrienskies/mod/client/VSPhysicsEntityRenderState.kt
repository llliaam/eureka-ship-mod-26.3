package org.valkyrienskies.mod.client

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState
import org.valkyrienskies.core.api.ships.properties.ShipTransform

class VSPhysicsEntityRenderState : LivingEntityRenderState() {
    var renderTransform: ShipTransform? = null
}
