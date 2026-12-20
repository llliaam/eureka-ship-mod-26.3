package org.valkyrienskies.mod.mixin.feature.world_border;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.border.WorldBorder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.valkyrienskies.mod.mixinducks.world.OfLevel;

/**
 * Level does not own the world border anymore. The server loads it from the saved data of the level.
 */
@Mixin(ServerLevel.class)
public class MixinServerLevel {
    @ModifyReturnValue(method = "getWorldBorder", at = @At("RETURN"))
    private WorldBorder setWorldBorderLevel(final WorldBorder worldBorder) {
        ((OfLevel) worldBorder).setLevel(ServerLevel.class.cast(this));
        return worldBorder;
    }
}
