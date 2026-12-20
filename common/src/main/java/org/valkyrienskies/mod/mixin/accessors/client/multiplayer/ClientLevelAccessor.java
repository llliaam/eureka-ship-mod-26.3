package org.valkyrienskies.mod.mixin.accessors.client.multiplayer;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.extract.LevelExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ClientLevel.class)
public interface ClientLevelAccessor {

    // 1.20.1 had a LevelRenderer here, 26.3 has a LevelExtractor that owns the dirty section tracking
    @Accessor
    LevelExtractor getLevelExtractor();
}
