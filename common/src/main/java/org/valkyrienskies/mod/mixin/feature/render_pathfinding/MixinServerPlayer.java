package org.valkyrienskies.mod.mixin.feature.render_pathfinding;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.debug.DebugSubscription;
import net.minecraft.util.debug.DebugSubscriptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.valkyrienskies.mod.common.config.VSGameConfig;

/**
 * 1.20.1 sent mob paths to every player from DebugPackets.sendPathFindingPacket when renderPathfinding was on. In
 * 26.3 paths are sent to players subscribed to {@link DebugSubscriptions#ENTITY_PATHS}, which vanilla only allows for
 * operators. With renderPathfinding on, any player that requests paths gets them, like in 1.20.1; the other debug
 * subscriptions keep the vanilla permission check.
 */
@Mixin(ServerPlayer.class)
public class MixinServerPlayer {

    @Shadow
    private Set<DebugSubscription<?>> requestedDebugSubscriptions;

    @ModifyReturnValue(method = "debugSubscriptions", at = @At("RETURN"))
    private Set<DebugSubscription<?>> allowPathSubscription(final Set<DebugSubscription<?>> original) {
        if (original.isEmpty() && VSGameConfig.COMMON.ADVANCED.getRenderPathfinding()
            && this.requestedDebugSubscriptions.contains(DebugSubscriptions.ENTITY_PATHS)) {
            return Set.of(DebugSubscriptions.ENTITY_PATHS);
        }
        return original;
    }
}
