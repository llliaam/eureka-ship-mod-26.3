package org.valkyrienskies.mod.common.util

import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.level.storage.ValueInput
import net.minecraft.world.phys.Vec3
import org.joml.Vector3d
import org.joml.Vector3dc
import org.valkyrienskies.core.api.ships.properties.ShipId
import org.valkyrienskies.mod.common.config.VSGameConfig
import org.valkyrienskies.mod.common.shipObjectWorld

object ReconnectedPlayerPosition {

    /**
     * Where on which ship a player disconnected.
     */
    data class OnShip(val shipId: ShipId, val positionInShip: Vector3dc)

    /**
     * @return the ship a player with the given saved data disconnected on, or null if they should use the position
     * they were saved at.
     */
    @JvmStatic
    fun getOnShip(input: ValueInput, level: ServerLevel): OnShip? {
        if (!VSGameConfig.SERVER.teleportReconnectedPlayers) return null
        // No ship id means the player did not disconnect off of any ship
        val lastShipId = input.getLong("LastShipId").orElse(null) ?: return null
        // Don't teleport if the ship doesn't exist anymore
        level.shipObjectWorld.allShips.getById(lastShipId) ?: return null
        return OnShip(
            lastShipId,
            Vector3d(
                input.getDoubleOr("RelativeShipX", 0.0),
                input.getDoubleOr("RelativeShipY", 0.0),
                input.getDoubleOr("RelativeShipZ", 0.0)
            )
        )
    }

    /**
     * @return where [onShip] is in the world now, or null if the ship doesn't exist anymore
     */
    @JvmStatic
    fun toWorld(onShip: OnShip, level: ServerLevel): Vec3? {
        val ship = level.shipObjectWorld.allShips.getById(onShip.shipId) ?: return null
        // Translate ship coords to world coords
        return ship.shipToWorld.transformPosition(onShip.positionInShip, Vector3d()).toMinecraft()
    }

    /**
     * @return where a player with the given saved data should reappear because they disconnected on a ship, or null if
     * they should use the position they were saved at.
     */
    @JvmStatic
    fun get(input: ValueInput, level: ServerLevel): Vec3? = getOnShip(input, level)?.let { toWorld(it, level) }

    /**
     * The ship keeps moving while the client of a reconnected player loads the world, so the player is moved to the
     * same spot on the ship again once it has loaded.
     */
    @JvmStatic
    fun onClientLoaded(player: ServerPlayer, onShip: OnShip) {
        val position = toWorld(onShip, player.level()) ?: return
        player.connection.teleport(position.x, position.y, position.z, player.yRot, player.xRot)
    }
}
