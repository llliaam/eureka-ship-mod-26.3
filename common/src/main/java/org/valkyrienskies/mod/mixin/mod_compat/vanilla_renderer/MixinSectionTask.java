package org.valkyrienskies.mod.mixin.mod_compat.vanilla_renderer;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher.RenderSection;
import net.minecraft.core.BlockPos;
import org.joml.Matrix4dc;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.valkyrienskies.core.api.ships.ClientShip;
import org.valkyrienskies.mod.mixinducks.client.render.RenderSectionDuck;

@Mixin(RenderSection.SectionTask.class)
public class MixinSectionTask {

    /**
     * Vanilla compiles the sections closest to the camera first, but ship sections are extremely far away, so they would
     * always be compiled last. This returns the position of the ship section in the world instead.
     *
     * <p>Replaces the 1.20.1 fix in RenderChunk.getDistToPlayerSqr. The compile queue runs on render worker threads,
     * so the ship is read from the section instead of the ship world.
     */
    @WrapOperation(
        method = "getRenderOrigin",
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/client/renderer/chunk/SectionRenderDispatcher$RenderSection;renderOrigin:Lnet/minecraft/core/BlockPos$MutableBlockPos;"
        )
    )
    private BlockPos.MutableBlockPos useShipSectionPositionInWorld(final RenderSection section,
        final Operation<BlockPos.MutableBlockPos> original) {
        final BlockPos.MutableBlockPos origin = original.call(section);
        final ClientShip ship = ((RenderSectionDuck) section).vs$getShip();
        if (ship == null) {
            return origin;
        }
        final Matrix4dc shipToWorld = ship.getRenderTransform().getShipToWorld();
        final Vector3d center = shipToWorld.transformPosition(
            new Vector3d(origin.getX() + 8.0, origin.getY() + 8.0, origin.getZ() + 8.0));
        // The queue measures the distance to the center of this block, so subtract half a block
        return new BlockPos.MutableBlockPos(center.x - 0.5, center.y - 0.5, center.z - 0.5);
    }
}
