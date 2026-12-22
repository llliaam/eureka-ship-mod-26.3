package org.valkyrienskies.mod.mixin.feature.teleport_reconnected_player_to_ship;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.valkyrienskies.mod.mixinducks.feature.teleport_reconnected_player_to_ship.ReconnectedPlayerDuck;

@Mixin(ServerGamePacketListenerImpl.class)
public class MixinServerGamePacketListenerImpl {

    @Shadow
    public ServerPlayer player;

    /**
     * The client of a joining player shows a loading screen first, and the ship moves on meanwhile. Put the player
     * back on the same spot of the ship when the client is done.
     */
    @Inject(method = "markClientLoaded", at = @At("TAIL"))
    private void moveToShipAgain(final CallbackInfo ci) {
        ((ReconnectedPlayerDuck) player).vs$onClientLoaded();
    }
}
