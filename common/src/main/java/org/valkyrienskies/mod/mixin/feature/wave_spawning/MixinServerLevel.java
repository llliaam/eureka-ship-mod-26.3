package org.valkyrienskies.mod.mixin.feature.wave_spawning;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.raid.Raids;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.valkyrienskies.mod.mixinducks.world.OfLevel;

@Mixin(ServerLevel.class)
public class MixinServerLevel {
    @Shadow
    @Final
    private Raids raids;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void setRaidsLevel(final CallbackInfo ci) {
        ((OfLevel) this.raids).setLevel(ServerLevel.class.cast(this));
    }
}
