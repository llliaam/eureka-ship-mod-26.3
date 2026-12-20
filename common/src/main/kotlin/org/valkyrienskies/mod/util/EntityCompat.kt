package org.valkyrienskies.mod.util

import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile
import net.minecraft.world.phys.AABB
import org.joml.Matrix4dc
import org.joml.Vector3d
import org.valkyrienskies.mod.common.getShipManagingPos
import org.valkyrienskies.mod.common.getShipMountedToData
import org.valkyrienskies.mod.common.toWorldCoordinates
import org.valkyrienskies.mod.common.util.EntityDragger
import org.valkyrienskies.mod.common.util.toJOML
import org.valkyrienskies.mod.common.util.toMinecraft

/**
 * Same meaning as the 1.20.1 method of this name. [Entity.isLocalInstanceAuthoritative] only differs for players on
 * the server, which are client authoritative now but used to count as controlled by the server instance.
 */
val Entity.isControlledByLocalInstance: Boolean
    get() = isLocalInstanceAuthoritative ||
        (this is Player && !level().isClientSide && controllingPassenger == null)

/**
 * Hurting projectiles used to store their acceleration as a vector. They now accelerate along their movement, so the
 * direction follows from the rotated delta movement and only the length has to be transformed.
 */
fun AbstractHurtingProjectile.transformAcceleration(transform: Matrix4dc) {
    accelerationPower *= transform.transformDirection(Vector3d(1.0, 0.0, 0.0)).length()
}

/**
 * Squared distance in the world from the eyes of this player to [box], which may be in the shipyard.
 */
fun Player.squaredEyeDistanceInclShips(box: AABB): Double {
    val level = level()
    val mountedTo = getShipMountedToData(this)
    val eyePosition = if (mountedTo != null) {
        mountedTo.mountPosInShip.toMinecraft().add(0.0, eyeHeight.toDouble(), 0.0)
    } else {
        with(EntityDragger) { serversideEyePosition() }
    }
    val eyeInWorld = level.toWorldCoordinates(eyePosition)

    val ship = level.getShipManagingPos(box.center) ?: return box.distanceToSqr(eyeInWorld)

    val eyeInShip = ship.worldToShip.transformPosition(eyeInWorld.toJOML())
    val closest = Vector3d(
        eyeInShip.x.coerceIn(box.minX, box.maxX),
        eyeInShip.y.coerceIn(box.minY, box.maxY),
        eyeInShip.z.coerceIn(box.minZ, box.maxZ)
    )
    return ship.shipToWorld.transformPosition(closest).distanceSquared(eyeInWorld.toJOML())
}
