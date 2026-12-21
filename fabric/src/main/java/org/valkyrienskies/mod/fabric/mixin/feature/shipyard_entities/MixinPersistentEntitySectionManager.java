package org.valkyrienskies.mod.fabric.mixin.feature.shipyard_entities;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntitySectionStorage;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.valkyrienskies.mod.mixinducks.world.OfLevel;

// After C2ME (1100), which overwrites processUnloads
@Mixin(value = PersistentEntitySectionManager.class, priority = 1200)
public abstract class MixinPersistentEntitySectionManager implements OfLevel {
    @Shadow
    @Final
    EntitySectionStorage<Entity> sectionStorage;

    @Unique
    private Level valkyrienskies$level;

    @Override
    public Level getLevel() {
        return valkyrienskies$level;
    }

    @Override
    public void setLevel(final Level level) {
        this.valkyrienskies$level = level;
        ((OfLevel) this.sectionStorage).setLevel(level);
    }

    /**
     * This fixes this function randomly crashing. I'm not sure why but the removeIf() function is buggy
     *
     * <p>1.20.1 caught the exceptions inside the removeIf() predicate. C2ME replaces the whole method, so there is no
     * removeIf() to hook then; the method itself is guarded instead. The common mixin already handles each chunk.
     */
    @WrapMethod(method = "processUnloads")
    private void processUnloads_catchException(final Operation<Void> original) {
        try {
            original.call();
        } catch (final Exception e) {
            e.printStackTrace();
        }
    }
}
