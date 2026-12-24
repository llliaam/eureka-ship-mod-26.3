package org.valkyrienskies.mod.common.util

import net.minecraft.client.Minecraft
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.core.SectionPos
import net.minecraft.server.level.ServerLevel
import net.minecraft.util.Mth
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.level.Level
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.Vec3
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.item.ItemStack
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.EntityCollisionContext
import net.minecraft.world.phys.shapes.VoxelShape
import org.joml.Matrix4d
import org.joml.Matrix4dc
import org.joml.Vector3d
import org.joml.Vector3dc
import kotlin.math.max
import kotlin.math.min
import org.joml.primitives.AABBd
import org.joml.primitives.AABBdc
import org.joml.primitives.AABBi
import org.valkyrienskies.core.api.ships.Ship
import org.valkyrienskies.core.internal.collision.VsiConvexPolygonc
import org.valkyrienskies.core.util.extend
import org.valkyrienskies.core.util.toAABBd
import org.valkyrienskies.mod.common.allShips
import org.valkyrienskies.mod.common.dimensionId
import org.valkyrienskies.mod.common.getLoadedShipManagingPos
import org.valkyrienskies.mod.common.hasShipObjectWorld
import org.valkyrienskies.mod.common.shipObjectWorld
import org.valkyrienskies.mod.common.vsCore
import org.valkyrienskies.mod.mixinducks.feature.tickets.PlayerKnownShipsDuck
import org.valkyrienskies.mod.util.BugFixUtil
import java.util.stream.Stream

object EntityShipCollisionUtils {
    private const val PARTICLE_COLLISION_BOX_EXPANSION = 0.00390625 //1.0 / 256.0

    private val collider = vsCore.entityPolygonCollider

    private fun getShipyardChunkAABBAround(ship: Ship): AABBi {
        val box = AABBi()
        // Since we don't know how big the ship is vertically we'll just have to trust the shipAABB and add some margin of error.
        val minY = (ship.shipAABB?.minY() ?: Mth.floor(ship.transform.position.y())) - 16
        val maxY = (ship.shipAABB?.maxY() ?: Mth.ceil(ship.transform.position.y())) + 16
        ship.activeChunksSet.forEach { x, z ->
            val minX = SectionPos.sectionToBlockCoord(x)
            val minZ = SectionPos.sectionToBlockCoord(z)
            val maxX = SectionPos.sectionToBlockCoord(x, 15)
            val maxZ = SectionPos.sectionToBlockCoord(z, 15)
            box.union(minX, minY, minZ).union(maxX, maxY, maxZ)
        }
        return box
    }

    private fun getAllShipsIntersectingEvenIfNotYetFullyLoaded(level: Level, aabb: AABBd): Stream<Ship> {
        // shipAABB and worldAABB are sometimes too small when ship was just loaded for the first time.
        // To circumvent this, we use activeChunksSet to find a rougher bounding box which should always contain the entire ship.
        return level.allShips.stream().filter { ship ->
            ship.chunkClaimDimension == level.dimensionId &&
            getShipyardChunkAABBAround(ship).toAABBd(AABBd()).transform(ship.shipToWorld).intersectsAABB(aabb)
        }
    }

    /**
     * Not in 1.20.1, which used [Level.getBlockCollisions] here. That context compares the entity's world height with
     * the block's shipyard height, so blocks whose shape depends on where the entity is (scaffolding: solid only from
     * above) took the wrong shape. This context uses the entity's height in the ship.
     */
    @JvmStatic
    fun shipCollisionContext(entity: Entity?, worldToShip: Matrix4dc): CollisionContext {
        if (entity == null) return CollisionContext.empty()
        // A little up, so that rounding in the transform does not drop an entity standing on top through scaffolding
        val bottomInShip = worldToShip.transformPosition(Vector3d(entity.x, entity.y, entity.z)).y + 1.0e-3
        return ShipEntityCollisionContext(entity, bottomInShip)
    }

    private class ShipEntityCollisionContext(entity: Entity, bottomInShip: Double) : EntityCollisionContext(
        entity.isDescending, false, bottomInShip,
        (entity as? LivingEntity)?.mainHandItem ?: ItemStack.EMPTY, false, entity
    )

    /**
     * Not in 1.20.1: whether ship blocks overlap [box] (world coordinates), used for the player's pose (crawling under a
     * trapdoor), which vanilla only checks against world blocks.
     */
    @JvmStatic
    fun collidesWithShipBlocks(entity: Entity, box: AABB): Boolean {
        val boxPolygon = collider.createPolygonFromAABB(box.toJOML(), IDENTITY)
        for (polygon in getShipPolygonsCollidingWithEntity(entity, Vec3.ZERO, box, entity.level())) {
            if (overlaps(boxPolygon, polygon)) return true
        }
        return false
    }

    private val IDENTITY: Matrix4dc = Matrix4d()

    // Separating axis test of two boxes given as convex polygons; a box's edges run along its face normals.
    private fun overlaps(a: VsiConvexPolygonc, b: VsiConvexPolygonc): Boolean {
        val axes = ArrayList<Vector3dc>()
        a.normals.forEach { axes.add(it) }
        b.normals.forEach { axes.add(it) }
        for (na in a.normals) for (nb in b.normals) {
            val cross = na.cross(nb, Vector3d())
            if (cross.lengthSquared() > 1.0e-12) axes.add(cross.normalize())
        }
        for (axis in axes) {
            var minA = Double.POSITIVE_INFINITY; var maxA = Double.NEGATIVE_INFINITY
            for (p in a.points) { val d = p.dot(axis); minA = min(minA, d); maxA = max(maxA, d) }
            var minB = Double.POSITIVE_INFINITY; var maxB = Double.NEGATIVE_INFINITY
            for (p in b.points) { val d = p.dot(axis); minB = min(minB, d); maxB = max(maxB, d) }
            if (maxA <= minB + 1.0e-7 || maxB <= minA + 1.0e-7) return false
        }
        return true
    }

    @JvmStatic
    fun isCollidingWithUnloadedShips(entity: Entity): Boolean {
        val level = entity.level()

        if (level is ServerLevel || (level.isClientSide && level is ClientLevel)) {
            if (level.isClientSide && level is ClientLevel &&
                Minecraft.getInstance().hasShipObjectWorld && !level.shipObjectWorld.isSyncedWithServer
            ) {
                return true
            }

            val aabb = entity.boundingBox.toJOML()
            return getAllShipsIntersectingEvenIfNotYetFullyLoaded(level, aabb)
                .allMatch { ship ->
                    if (entity is PlayerKnownShipsDuck && !entity.vs_isKnownShip(ship.id)) {
                        return@allMatch false
                    }
                    val aabbInShip = AABBd(aabb).transform(ship.worldToShip)
                    areAllChunksLoaded(ship, aabbInShip, level)
                }
                .not()
        }

        return false
    }

    private fun areAllChunksLoaded(ship: Ship, aABB: AABBdc, level: Level): Boolean {
        val minX = (Mth.floor(aABB.minX() - 1.0E-7) - 1) shr 4
        val maxX = (Mth.floor(aABB.maxX() + 1.0E-7) + 1) shr 4
        val minZ = (Mth.floor(aABB.minZ() - 1.0E-7) - 1) shr 4
        val maxZ = (Mth.floor(aABB.maxZ() + 1.0E-7) + 1) shr 4

        for (chunkX in minX..maxX) {
            for (chunkZ in minZ..maxZ) {
                if (ship.activeChunksSet.contains(chunkX, chunkZ) &&
                    level.getChunkForCollisions(chunkX, chunkZ) == null
                ) {
                    return false
                }
            }
        }

        return true
    }

    /**
     * @return [movement] modified such that the entity collides with ships.
     */
    fun adjustEntityMovementForShipCollisions(
        entity: Entity?,
        movement: Vec3,
        entityBoundingBox: AABB,
        world: Level
    ): Vec3 {
        // Inflate the bounding box more for players than other entities, to give players a better collision result.
        // Note that this increases the cost of doing collision, so we only do it for the players
        val inflation = if (entity is Player) 0.5 else 0.1
        val stepHeight: Double = entity?.maxUpStep()?.toDouble() ?: 0.0
        // Add [max(stepHeight - inflation, 0.0)] to search for polygons we might collide with while stepping

        // This part was slightly changed to inflate the bounding box in y-axis and adjust the center point. - Bunting_chj
        val collidingShipPolygons =
            getShipPolygonsCollidingWithEntity(
                entity, Vec3(movement.x(), movement.y() + stepHeight / 2, movement.z()),
                entityBoundingBox.inflate(inflation, inflation + stepHeight / 2, inflation), world
            )

        if (collidingShipPolygons.isEmpty()) {
            return movement
        }

        val collisionBoundingBox = if (entity == null) {
            entityBoundingBox.inflate(PARTICLE_COLLISION_BOX_EXPANSION)
        } else {
            entityBoundingBox
        }

        val (newMovement, shipCollidingWith) = collider.adjustEntityMovementForPolygonCollisions(
            movement.toJOML(), collisionBoundingBox.toJOML(), stepHeight, collidingShipPolygons
        )
        if (entity != null) {
            val standingOnShip = entity.level().getLoadedShipManagingPos(entity.onPos)
            if (shipCollidingWith != null && standingOnShip != null && standingOnShip.id == shipCollidingWith) {
                // Update the [IEntity.lastShipStoodOn]
                (entity as IEntityDraggingInformationProvider).draggingInformation.lastShipStoodOn = shipCollidingWith
                for (entityRiding in entity.indirectPassengers) {
                    (entityRiding as IEntityDraggingInformationProvider).draggingInformation.lastShipStoodOn = shipCollidingWith
                }
            }
        }
        return newMovement.toMinecraft()
    }

    fun getShipPolygonsCollidingWithEntity(
        entity: Entity?,
        movement: Vec3,
        entityBoundingBox: AABB,
        world: Level
    ): List<VsiConvexPolygonc> {
        val entityBoxWithMovement = entityBoundingBox.expandTowards(movement)
        val collidingPolygons: MutableList<VsiConvexPolygonc> = ArrayList()
        val entityBoundingBoxExtended = entityBoundingBox.toJOML().extend(movement.toJOML())
        for (shipObject in world.shipObjectWorld.loadedShips.getIntersecting(entityBoundingBoxExtended, world.dimensionId)) {
            val shipTransform = shipObject.transform
            val entityPolyInShipCoordinates: VsiConvexPolygonc = collider.createPolygonFromAABB(
                entityBoxWithMovement.toJOML(),
                shipTransform.worldToShip
            )
            val entityBoundingBoxInShipCoordinates: AABBdc = entityPolyInShipCoordinates.getEnclosingAABB(AABBd())
            if (BugFixUtil.isCollisionBoxTooBig(entityBoundingBoxInShipCoordinates.toMinecraft())) {
                // Box too large, skip it
                continue
            }
            val shipBlockCollisionStream =
                world.getBlockCollisionsFromContext(
                    shipCollisionContext(entity, shipTransform.worldToShip), entityBoundingBoxInShipCoordinates.toMinecraft()
                )
            shipBlockCollisionStream.forEach { voxelShape: VoxelShape ->
                voxelShape.forAllBoxes { minX, minY, minZ, maxX, maxY, maxZ ->
                    val shipPolygon: VsiConvexPolygonc = vsCore.entityPolygonCollider.createPolygonFromAABB(
                        AABBd(minX, minY, minZ, maxX, maxY, maxZ),
                        shipTransform.shipToWorld,
                        shipObject.id
                    )
                    collidingPolygons.add(shipPolygon)
                }
            }
        }
        return collidingPolygons
    }
}
