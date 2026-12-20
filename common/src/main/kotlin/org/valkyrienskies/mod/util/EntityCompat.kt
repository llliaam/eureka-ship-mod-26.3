package org.valkyrienskies.mod.util

import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile
import org.joml.Matrix4dc
import org.joml.Vector3d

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
