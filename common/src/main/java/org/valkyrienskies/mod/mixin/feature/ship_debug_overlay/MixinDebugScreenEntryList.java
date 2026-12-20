package org.valkyrienskies.mod.mixin.feature.ship_debug_overlay;

import java.util.Map;
import net.minecraft.client.gui.components.debug.DebugScreenEntryList;
import net.minecraft.client.gui.components.debug.DebugScreenEntryStatus;
import net.minecraft.client.gui.components.debug.DebugScreenProfile;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.valkyrienskies.mod.client.debug.VSDebugScreenEntries;

/**
 * Shows the VS2 F3 lines with the F3 overlay in the default profile, as they were always shown in 1.20.1.
 */
@Mixin(DebugScreenEntryList.class)
public class MixinDebugScreenEntryList {

    @Shadow
    @Final
    private Map<Identifier, DebugScreenEntryStatus> allStatuses;

    @Inject(method = "resetToProfile", at = @At("TAIL"))
    private void addShipEntries(final DebugScreenProfile profile, final CallbackInfo ci) {
        if (profile == DebugScreenProfile.DEFAULT) {
            VSDebugScreenEntries.addDefaultStatuses(this.allStatuses);
        }
    }
}
