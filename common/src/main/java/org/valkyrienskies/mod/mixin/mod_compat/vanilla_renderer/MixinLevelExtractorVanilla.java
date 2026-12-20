package org.valkyrienskies.mod.mixin.mod_compat.vanilla_renderer;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.valkyrienskies.core.api.ships.ClientShip;
import org.valkyrienskies.core.api.ships.properties.ShipTransform;
import org.valkyrienskies.mod.common.VSGameUtilsKt;
import org.valkyrienskies.mod.mixinducks.client.render.LevelRendererVanillaDuck;

/**
 * 26.3 moved the per frame section setup of 1.20.1 {@code LevelRenderer.setupRender} into {@link LevelExtractor}.
 */
@Mixin(LevelExtractor.class)
public class MixinLevelExtractorVanilla {

    @Shadow
    @Final
    private Minecraft minecraft;
    @Shadow
    @Final
    private LevelRenderer levelRenderer;

    @Unique
    private Long lastMountedShipId = null;
    @Unique
    private ShipTransform lastTransform = null;

    /**
     * Force frustum update if the ship moves and the camera doesn't
     *
     * <p>1.20.1 replaced the vanilla flag with this check while mounted, which dropped frustum updates that vanilla
     * requested. Here both are kept.
     */
    @ModifyExpressionValue(
        method = "extract",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/SectionOcclusionGraph;consumeFrustumUpdate()Z"
        )
    )
    private boolean getNeedsFrustumUpdate(final boolean needsFrustumUpdate) {
        // force frustum update if default behaviour says to OR if the player is mounted to a moving ship
        final Player player = this.minecraft.player;
        if (player == null || !(VSGameUtilsKt.getShipMountedTo(player) instanceof final ClientShip ship)) {
            this.lastMountedShipId = null;
            return needsFrustumUpdate;
        }
        final ShipTransform transform = ship.getRenderTransform();
        if (this.lastMountedShipId == null || this.lastMountedShipId.longValue() != ship.getId()
            || this.lastTransform == null) {
            this.lastMountedShipId = ship.getId();
            this.lastTransform = transform;
            return true;
        }
        final boolean needUpdate =
            this.lastTransform != transform && !this.lastTransform.getShipToWorld().equals(transform.getShipToWorld());
        this.lastTransform = transform;
        return needsFrustumUpdate || needUpdate;
    }

    /**
     * Add ship render sections to the visible sections every frame, before vanilla looks for dirty sections to compile.
     */
    @Inject(
        method = "extract",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientLevel;getChunkSource()Lnet/minecraft/client/multiplayer/ClientChunkCache;"
        )
    )
    private void addShipVisibleSections(final DeltaTracker deltaTracker, final Camera camera,
        final float worldPartialTicks, final CallbackInfo ci) {
        ((LevelRendererVanillaDuck) this.levelRenderer).vs$addShipVisibleChunks(camera.getCullFrustum());
    }
}
