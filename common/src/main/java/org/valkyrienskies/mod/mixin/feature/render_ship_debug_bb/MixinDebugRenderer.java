package org.valkyrienskies.mod.mixin.feature.render_ship_debug_bb;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.debug.DebugRenderer;
import net.minecraft.gizmos.GizmoProperties;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Intersectiond;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector2d;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.joml.Vector3f;
import org.joml.primitives.AABBic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.valkyrienskies.core.api.ships.ClientShip;
import org.valkyrienskies.core.api.ships.properties.ShipTransform;
import org.valkyrienskies.core.internal.world.VsiClientShipWorld;
import org.valkyrienskies.mod.common.VSGameUtilsKt;
import org.valkyrienskies.mod.common.util.DragInfoReporter;
import org.valkyrienskies.mod.common.util.VectorConversionsMCKt;

/**
 * 1.20.1 drew these lines into its own buffer in DebugRenderer.render. 26.3 draws debug lines as gizmos in world
 * coordinates, emitted from DebugRenderer.emitGizmos, so the same lines are emitted as gizmos here: the pose stack
 * transform of 1.20.1 (translate to the ship, then rotate with the ship) is applied to the points directly, and the
 * xray render type (no depth test) is {@link GizmoProperties#setAlwaysOnTop()}.
 */
@Mixin(DebugRenderer.class)
public class MixinDebugRenderer {

    @Unique
    private static final float VS_LINE_WIDTH = 2.5F;

    /**
     * This mixin renders ship bounding boxes and center of masses.
     *
     * <p>They get rendered in the same pass as entities.
     */
    @Inject(method = "emitGizmos", at = @At("HEAD"))
    private void postRender(final Frustum frustum, final double cameraX, final double cameraY, final double cameraZ,
        final float partialTicks, final CallbackInfo ci) {

        final ClientLevel world = Minecraft.getInstance().level;
        final VsiClientShipWorld shipObjectClientWorld = VSGameUtilsKt.getShipObjectWorld(world);

        if (Minecraft.getInstance().debugEntries.isCurrentlyEnabled(DebugScreenEntries.ENTITY_HITBOXES)) {
            // Further on coordinates will be relative to (0, 0, 0).
            // This raycast is used to determine if player's line of sight to a ship is obstructed.
            // [Entity#pick] produces false results for blocks like tall grass, hence we do a verbose raycast
            // with a different ClipContext.Block.
            final Entity camera = Minecraft.getInstance().getCameraEntity();
            final Vec3 eyeVec = camera.getEyePosition(0.0F);
            final Vec3 viewVec = camera.getViewVector(0.0F).scale(20.0F);
            final Vec3 targetVec = eyeVec.add(viewVec);
            final HitResult hit = world.clip(
                new ClipContext(
                    eyeVec,
                    targetVec,
                    Block.COLLIDER,
                    ClipContext.Fluid.NONE,
                    camera
                )
            );
            // Reduced debug info (gamerule) disables ability to see normal hitboxes, so we disable ship ones too
            if (Minecraft.getInstance().showOnlyReducedInfo()) return;

            for (final ClientShip shipObjectClient : shipObjectClientWorld.getLoadedShips()) {
                final ShipTransform shipRenderTransform = shipObjectClient.getRenderTransform();
                final Vector3d shipRenderPosition = shipObjectClient.getRenderAABB().center(new Vector3d());
                final Quaternionf shipRenderRotate = shipRenderTransform.getRotation().get(new Quaternionf());
                // First, move to the location of the ship.

                final boolean xrayEligible =
                    // Allow for spectators and creative builders.
                    Minecraft.getInstance().player.isSpectator() || Minecraft.getInstance().player.isCreative()
                        ||
                    // Force xray if player is already inside the ship.
                        shipObjectClient.getRenderAABB().containsPoint(
                            VectorConversionsMCKt.toJOML(Minecraft.getInstance().player.position())
                        )
                        ||
                    // Otherwise, only allow if line of sight to ship is not obstructed by a solid block.
                        shipObjectClient.getRenderAABB().intersectsLineSegment(
                            cameraX, cameraY, cameraZ,
                            hit.getLocation().x, hit.getLocation().y, hit.getLocation().z,
                            new Vector2d()
                        ) != Intersectiond.OUTSIDE
                    ;

                final AABBic shipAABB = shipObjectClient.getShipAABB();
                AABB renderAABB = VectorConversionsMCKt.toMinecraft(shipObjectClient.getRenderAABB());
                renderAABB = new AABB(
                    renderAABB.maxX - shipRenderPosition.x(), renderAABB.maxY - shipRenderPosition.y(), renderAABB.maxZ - shipRenderPosition.z(),
                    renderAABB.minX - shipRenderPosition.x(), renderAABB.minY - shipRenderPosition.y(), renderAABB.minZ - shipRenderPosition.z()
                );

                if (shipAABB == null) {
                    // Ship with no blocks, something is wrong. Rendering a small marker in its position.
                    vs_renderLineBox(shipRenderPosition, null, renderAABB, 1.0F, 0.0F, 0.0F, 1.0F, xrayEligible);
                    continue;
                }

                // Bounding Box
                vs_renderLineBox(shipRenderPosition, null, renderAABB, 234.0F / 255.0F, 0.0F, 217.0f / 255.0f, 1.0F,
                    false);

                // The following all rotate along with the ship.
                // Ship Block Bounding Box
                final Vector3dc centerOfShip = shipAABB.center(new Vector3d());
                final AABB shipVoxelAABBAfterOffset =
                    new AABB(
                        shipAABB.minX() - centerOfShip.x(),
                        shipAABB.minY() - centerOfShip.y(),
                        shipAABB.minZ() - centerOfShip.z(),
                        shipAABB.maxX() - centerOfShip.x(),
                        shipAABB.maxY() - centerOfShip.y(),
                        shipAABB.maxZ() - centerOfShip.z()
                    );
                vs_renderLineBox(shipRenderPosition, shipRenderRotate, shipVoxelAABBAfterOffset,
                    0.5F, 0.0F, 0.0F, 1.0F, false);

                // Render center of mass as a small cube
                final Vector3d centerOfMass = shipRenderTransform.getPositionInModel().sub(centerOfShip, new Vector3d());
                final double comBoxSize = .25;
                final AABB comBox = AABB.ofSize(VectorConversionsMCKt.toMinecraft(centerOfMass), comBoxSize, comBoxSize, comBoxSize);
                vs_renderLineBox(shipRenderPosition, shipRenderRotate, comBox,
                    250.0F / 255.0F, 194.0F / 255.0F, 19.0F / 255.0F, 1.0F, xrayEligible);
                // Render gizmos (X, Y, Z axes from center of mass)
                if (xrayEligible) {
                    vs_renderGizmoInsideAABB(
                        shipRenderPosition, shipRenderRotate,
                        shipVoxelAABBAfterOffset,
                        centerOfMass.x, centerOfMass.y, centerOfMass.z, 1.0F, .125F
                    );
                }
                // Render the ship's drag and lift forces as lines
                final Vector3dc dragForce = DragInfoReporter.INSTANCE.getShipDragValues().get(shipObjectClient.getId());
                final Vector3dc liftForce = DragInfoReporter.INSTANCE.getShipLiftValues().get(shipObjectClient.getId());
                if (dragForce != null) {
                    vs_renderForce(shipRenderPosition, shipRenderRotate, shipRenderPosition, dragForce,
                        0.01, 10.0, 0.0F, 0.5F, 1.0F, 1.0F);
                }
                if (liftForce != null) {
                    vs_renderForce(shipRenderPosition, shipRenderRotate, shipRenderPosition, liftForce,
                        0.01, 10.0, 0.0F, 1.0F, 0.5F, 1.0F);
                }
            }
        }
    }

    /**
     * Transforms a point of the 1.20.1 pose (translated to {@code origin}, then rotated by {@code rotation}) to world
     * coordinates.
     */
    @Unique
    private static Vec3 vs_toWorld(final Vector3dc origin, final @Nullable Quaternionfc rotation,
        final double x, final double y, final double z) {
        final Vector3d v = new Vector3d(x, y, z);
        if (rotation != null) {
            v.rotate(new org.joml.Quaterniond(rotation.x(), rotation.y(), rotation.z(), rotation.w()));
        }
        return new Vec3(v.x + origin.x(), v.y + origin.y(), v.z + origin.z());
    }

    @Unique
    private static void vs_line(final Vector3dc origin, final @Nullable Quaternionfc rotation,
        final double ax, final double ay, final double az, final double bx, final double by, final double bz,
        final int argb, final boolean xray) {
        final GizmoProperties properties = Gizmos.line(vs_toWorld(origin, rotation, ax, ay, az),
            vs_toWorld(origin, rotation, bx, by, bz), argb, VS_LINE_WIDTH);
        if (xray) {
            properties.setAlwaysOnTop();
        }
    }

    /**
     * Same edges as 1.20.1 LevelRenderer.renderLineBox
     */
    @Unique
    private static void vs_renderLineBox(final Vector3dc origin, final @Nullable Quaternionfc rotation, final AABB box,
        final float r, final float g, final float b, final float a, final boolean xray) {
        final int c = ARGB.colorFromFloat(a, r, g, b);
        final double x0 = box.minX, y0 = box.minY, z0 = box.minZ, x1 = box.maxX, y1 = box.maxY, z1 = box.maxZ;
        vs_line(origin, rotation, x0, y0, z0, x1, y0, z0, c, xray);
        vs_line(origin, rotation, x0, y0, z0, x0, y1, z0, c, xray);
        vs_line(origin, rotation, x0, y0, z0, x0, y0, z1, c, xray);
        vs_line(origin, rotation, x1, y0, z0, x1, y1, z0, c, xray);
        vs_line(origin, rotation, x1, y1, z0, x0, y1, z0, c, xray);
        vs_line(origin, rotation, x0, y1, z0, x0, y1, z1, c, xray);
        vs_line(origin, rotation, x0, y1, z1, x0, y0, z1, c, xray);
        vs_line(origin, rotation, x0, y0, z1, x1, y0, z1, c, xray);
        vs_line(origin, rotation, x1, y0, z1, x1, y0, z0, c, xray);
        vs_line(origin, rotation, x0, y1, z1, x1, y1, z1, c, xray);
        vs_line(origin, rotation, x1, y0, z1, x1, y1, z1, c, xray);
        vs_line(origin, rotation, x1, y1, z0, x1, y1, z1, c, xray);
    }

    /**
     * 1.20.1 drew one line fading from the force color to transparent white. A gizmo line has one color, so the fade
     * is drawn as short segments.
     */
    @Unique
    private static void vs_renderForce(final Vector3dc origin, final Quaternionfc rotation, final Vector3dc pos,
        final Vector3dc force, final double scale, final double cap, final float r, final float g, final float b,
        final float alpha) {
        final Vector3d diff = new Vector3d(
            Math.min(Math.max(-cap, force.x() * scale), cap),
            Math.min(Math.max(-cap, force.y() * scale), cap),
            Math.min(Math.max(-cap, force.z() * scale), cap)
        );

        final int segments = 8;
        for (int i = 0; i < segments; i++) {
            final double t0 = (double) i / segments;
            final double t1 = (double) (i + 1) / segments;
            final float t = (float) ((t0 + t1) / 2.0);
            final int color = ARGB.colorFromFloat(alpha + (0.0F - alpha) * t, r + (1.0F - r) * t,
                g + (1.0F - g) * t, b + (1.0F - b) * t);
            vs_line(origin, rotation,
                pos.x() + diff.x * t0, pos.y() + diff.y * t0, pos.z() + diff.z * t0,
                pos.x() + diff.x * t1, pos.y() + diff.y * t1, pos.z() + diff.z * t1,
                color, false);
        }
    }

    @Unique
    private static void vs_renderGizmoInsideAABB(final Vector3dc origin, final Quaternionfc rotation, final AABB aABB,
        final double cx, final double cy, final double cz, final float alpha, final float gizmoSize) {
        vs_renderGizmoInsideAABB(origin, rotation, aABB.minX, aABB.minY, aABB.minZ, aABB.maxX, aABB.maxY, aABB.maxZ,
            cx, cy, cz, alpha, gizmoSize);
    }

    @Unique
    private static void vs_renderGizmoInsideAABB(
        final Vector3dc origin, final Quaternionfc rotation,
        final double minX, final double minY, final double minZ,
        final double maxX, final double maxY, final double maxZ,
        final double cx, final double cy, final double cz,
        final float alpha,
        final float gizmoSize
    ) {
        final float mx = (float) minX, my = (float) minY, mz = (float) minZ;
        final float Mx = (float) maxX, My = (float) maxY, Mz = (float) maxZ;
        final float fx = (float) cx, fy = (float) cy, fz = (float) cz;

        final Vector3f p1 = new Vector3f();
        final Vector3f p2 = new Vector3f();
        final Vector3f color = new Vector3f();

        final java.util.function.BiConsumer<Vector3f, Vector3f> line = (a, b) ->
            vs_line(origin, rotation, a.x, a.y, a.z, b.x, b.y, b.z,
                ARGB.colorFromFloat(alpha, color.x, color.y, color.z), true);

        color.set(1, 0, 0);
        line.accept(p1.set(mx, fy, fz), p2.set(Mx, fy, fz));
        line.accept(p1.set(mx, fy - gizmoSize, fz - gizmoSize), p2.set(mx, fy + gizmoSize, fz + gizmoSize));
        line.accept(p1.set(mx, fy - gizmoSize, fz + gizmoSize), p2.set(mx, fy + gizmoSize, fz - gizmoSize));
        final float backX = Mx - gizmoSize;
        line.accept(p1.set(backX, fy - gizmoSize, fz), p2.set(Mx, fy, fz));
        line.accept(p1.set(backX, fy + gizmoSize, fz), p2.set(Mx, fy, fz));
        line.accept(p1.set(backX, fy, fz - gizmoSize), p2.set(Mx, fy, fz));
        line.accept(p1.set(backX, fy, fz + gizmoSize), p2.set(Mx, fy, fz));

        color.set(0, 1, 0);
        line.accept(p1.set(fx, my, fz), p2.set(fx, My, fz));
        line.accept(p1.set(fx - gizmoSize, my, fz - gizmoSize), p2.set(fx + gizmoSize, my, fz + gizmoSize));
        line.accept(p1.set(fx - gizmoSize, my, fz + gizmoSize), p2.set(fx + gizmoSize, my, fz - gizmoSize));
        final float backY = My - gizmoSize;
        line.accept(p1.set(fx - gizmoSize, backY, fz), p2.set(fx, My, fz));
        line.accept(p1.set(fx + gizmoSize, backY, fz), p2.set(fx, My, fz));
        line.accept(p1.set(fx, backY, fz - gizmoSize), p2.set(fx, My, fz));
        line.accept(p1.set(fx, backY, fz + gizmoSize), p2.set(fx, My, fz));

        color.set(0, 0, 1);
        line.accept(p1.set(fx, fy, mz), p2.set(fx, fy, Mz));
        line.accept(p1.set(fx - gizmoSize, fy - gizmoSize, mz), p2.set(fx + gizmoSize, fy + gizmoSize, mz));
        line.accept(p1.set(fx - gizmoSize, fy + gizmoSize, mz), p2.set(fx + gizmoSize, fy - gizmoSize, mz));
        final float backZ = Mz - gizmoSize;
        line.accept(p1.set(fx - gizmoSize, fy, backZ), p2.set(fx, fy, Mz));
        line.accept(p1.set(fx + gizmoSize, fy, backZ), p2.set(fx, fy, Mz));
        line.accept(p1.set(fx, fy - gizmoSize, backZ), p2.set(fx, fy, Mz));
        line.accept(p1.set(fx, fy + gizmoSize, backZ), p2.set(fx, fy, Mz));
    }
}
