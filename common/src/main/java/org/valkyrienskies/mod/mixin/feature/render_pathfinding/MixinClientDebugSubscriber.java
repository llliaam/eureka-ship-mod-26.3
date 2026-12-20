package org.valkyrienskies.mod.mixin.feature.render_pathfinding;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.Set;
import net.minecraft.client.multiplayer.ClientDebugSubscriber;
import net.minecraft.util.debug.DebugSubscription;
import net.minecraft.util.debug.DebugSubscriptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.valkyrienskies.mod.common.config.VSGameConfig;

/**
 * Asks the server for mob paths when renderPathfinding is on (see MixinServerPlayer).
 */
@Mixin(ClientDebugSubscriber.class)
public class MixinClientDebugSubscriber {

    @ModifyReturnValue(method = "requestedSubscriptions", at = @At("RETURN"))
    private Set<DebugSubscription<?>> requestPaths(final Set<DebugSubscription<?>> subscriptions) {
        if (VSGameConfig.COMMON.ADVANCED.getRenderPathfinding()) {
            subscriptions.add(DebugSubscriptions.ENTITY_PATHS);
        }
        return subscriptions;
    }
}
