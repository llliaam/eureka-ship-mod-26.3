package org.valkyrienskies.mod.mixin.feature.ship_debug_overlay;

import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.gui.components.debug.DebugScreenEntry;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.valkyrienskies.mod.client.debug.VSDebugScreenEntries;

/**
 * 1.20.1 injected into DebugScreenOverlay.getGameInformation/getSystemInformation, which are gone in 26.3.
 */
@Mixin(DebugScreenEntries.class)
public class MixinDebugScreenEntries {

    @Shadow
    private static Identifier register(final Identifier identifier, final DebugScreenEntry entry) {
        throw new AssertionError();
    }

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void registerShipEntries(final CallbackInfo ci) {
        VSDebugScreenEntries.register((id, entry) -> register(id, entry));
    }
}
