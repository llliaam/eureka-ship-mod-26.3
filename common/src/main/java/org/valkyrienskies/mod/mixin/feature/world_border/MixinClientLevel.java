package org.valkyrienskies.mod.mixin.feature.world_border;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.border.WorldBorder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.valkyrienskies.mod.mixinducks.world.OfLevel;

@Mixin(ClientLevel.class)
public class MixinClientLevel {
    @ModifyReturnValue(method = "getWorldBorder", at = @At("RETURN"))
    private WorldBorder setWorldBorderLevel(final WorldBorder worldBorder) {
        ((OfLevel) worldBorder).setLevel(ClientLevel.class.cast(this));
        return worldBorder;
    }
}
