package org.valkyrienskies.mod.mixin.feature.thrown_velocity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.valkyrienskies.core.api.ships.Ship;
import org.valkyrienskies.mod.api.ValkyrienSkies;
import org.valkyrienskies.mod.common.VSGameUtilsKt;
import org.valkyrienskies.mod.common.util.EntityDraggingInformation;
import org.valkyrienskies.mod.common.util.IEntityDraggingInformationProvider;

@Mixin(LivingEntity.class)
public abstract class MixinLivingEntity extends Entity {
    protected MixinLivingEntity(EntityType<?> entityType, Level level) {
        super(entityType, level);
    }

    /**
     * Player.drop in 1.20.1, which has been moved to LivingEntity.
     */
    @Inject(method = "createItemStackToDrop", at = @At("RETURN"))
    private void shipVelocityToThrownItem(CallbackInfoReturnable<ItemEntity> cir) {
        ItemEntity result = cir.getReturnValue();
        if (result == null || !Player.class.isInstance(this)) return;

        Ship ship = VSGameUtilsKt.getShipMountedTo(this);
        EntityDraggingInformation info = ((IEntityDraggingInformationProvider)this).getDraggingInformation();

        if (ship == null && info.isEntityBeingDraggedByAShip()) {
            ship = ValkyrienSkies.getShipById(level(), info.getLastShipStoodOn());
        }

        ((IEntityDraggingInformationProvider)result).vs$dragImmediately(ship);
    }
}
