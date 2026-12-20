package org.valkyrienskies.mod.mixin.feature.screen_distance_check;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.valkyrienskies.mod.common.VSGameUtilsKt;
import org.valkyrienskies.mod.common.util.EntityDragger;

@Mixin(AbstractContainerMenu.class)
public class MixinScreenHandler {

    // lets you use crafting tables
    @WrapOperation(
        method = "lambda$stillValid$0",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;isWithinBlockInteractionRange(Lnet/minecraft/core/BlockPos;D)Z"
        )
    )
    private static boolean includeShipsInDistanceCheck(
        final Player receiver, final BlockPos pos, final double buffer, final Operation<Boolean> original) {
        final Vec3 eye = EntityDragger.INSTANCE.serversideEyePosition(receiver);
        return VSGameUtilsKt.squaredDistanceToInclShips(receiver, eye.x, eye.y, eye.z) <= 64.0;
    }
}
