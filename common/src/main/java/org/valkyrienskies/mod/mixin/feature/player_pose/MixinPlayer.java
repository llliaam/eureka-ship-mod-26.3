package org.valkyrienskies.mod.mixin.feature.player_pose;

import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.valkyrienskies.mod.common.util.EntityShipCollisionUtils;

/**
 * Not in 1.20.1: the pose check only looked at world blocks, so a trapdoor closed over a player on a ship did not make
 * the player crawl. Also check ship blocks.
 */
@Mixin(Player.class)
public abstract class MixinPlayer {

    @Shadow
    protected abstract void updatePlayerPose();

    @Inject(method = "canPlayerFitWithinBlocksAndEntitiesWhen", at = @At("RETURN"), cancellable = true)
    private void checkShipBlocks(final Pose newPose, final CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && vs$collidesWithShipBlocks(newPose)) {
            cir.setReturnValue(false);
        }
    }

    /**
     * Vanilla updates the pose after the player moved. A ship block that now overlaps the player (a trapdoor closed over
     * the head) would make the ship collision push the player into the deck first, so update the pose before the move
     * too, as the world would have done it.
     */
    @Inject(method = "tick", at = @At("HEAD"))
    private void updatePoseBeforeMove(final CallbackInfo ci) {
        final Player self = Player.class.cast(this);
        if (!self.isSpectator() && !self.isPassenger() && vs$collidesWithShipBlocks(self.getPose())) {
            updatePlayerPose();
        }
    }

    @Unique
    private boolean vs$collidesWithShipBlocks(final Pose pose) {
        final Player self = Player.class.cast(this);
        // The bottom is left out: the deck under the player must not count, even if the player sinks into it a little
        final AABB box = self.getDimensions(pose).makeBoundingBox(self.position()).deflate(1.0E-7);
        final AABB boxAboveFeet = box.setMinY(Math.min(box.minY + 0.25, box.maxY));
        return EntityShipCollisionUtils.collidesWithShipBlocks(self, boxAboveFeet);
    }
}
