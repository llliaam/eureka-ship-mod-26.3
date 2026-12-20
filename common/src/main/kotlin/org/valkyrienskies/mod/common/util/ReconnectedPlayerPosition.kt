package org.valkyrienskies.mod.common.util

import net.minecraft.server.level.ServerLevel
import net.minecraft.world.level.storage.ValueInput
import net.minecraft.world.phys.Vec3
import org.joml.Vector3d
import org.valkyrienskies.mod.common.config.VSGameConfig
import org.valkyrienskies.mod.common.shipObjectWorld

object ReconnectedPlayerPosition {

    /**
     * @return where a player with the given saved data should reappear because they disconnected on a ship, or null if
     * they should use the position they were saved at.
     */
    @JvmStatic
    fun get(input: ValueInput, level: ServerLevel): Vec3? {
        if (!VSGameConfig.SERVER.teleportReconnectedPlayers) return null
        // No ship id means the player did not disconnect off of any ship
        val lastShipId = input.getLong("LastShipId").orElse(null) ?: return null
        // Don't teleport if the ship doesn't exist anymore
        val ship = level.shipObjectWorld.allShips.getById(lastShipId) ?: return null

        // Translate ship coords to world coords
        return ship.shipToWorld.transformPosition(
            Vector3d(
                input.getDoubleOr("RelativeShipX", 0.0),
                input.getDoubleOr("RelativeShipY", 0.0),
                input.getDoubleOr("RelativeShipZ", 0.0)
            )
        ).toMinecraft()
    }
}
