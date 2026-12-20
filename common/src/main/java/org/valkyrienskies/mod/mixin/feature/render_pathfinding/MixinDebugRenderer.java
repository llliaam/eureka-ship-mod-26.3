package org.valkyrienskies.mod.mixin.feature.render_pathfinding;

import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.client.renderer.debug.DebugRenderer;
import net.minecraft.client.renderer.debug.PathfindingRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.valkyrienskies.mod.common.config.VSGameConfig;

/**
 * 1.20.1 called the pathfinding renderer from DebugRenderer.render. In 26.3 the debug renderers are a list built in
 * refreshRendererList, so the pathfinding renderer is added there.
 */
@Mixin(DebugRenderer.class)
public class MixinDebugRenderer {

    @Shadow
    @Final
    private List<DebugRenderer.SimpleDebugRenderer> renderers;

    @Inject(method = "refreshRendererList", at = @At("TAIL"))
    private void addPathfindingRenderer(final CallbackInfo ci) {
        if (VSGameConfig.COMMON.ADVANCED.getRenderPathfinding() && !SharedConstants.DEBUG_PATHFINDING) {
            this.renderers.add(new PathfindingRenderer());
        }
    }
}
