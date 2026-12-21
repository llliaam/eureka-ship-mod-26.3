package org.valkyrienskies.eureka.registry;

import net.minecraft.world.item.ItemStack;

public abstract class FuelRegistry {
    public static FuelRegistry INSTANCE = null;

    /**
     * Burn time of one item in a furnace in ticks, 0 if it is not a fuel. Burn times are data driven, so this can only
     * be called on the server. Use {@link #isFuel} where the client asks too.
     */
    public abstract int get(ItemStack stack);

    /**
     * Whether a furnace accepts the item as fuel. Works on both sides.
     */
    public abstract boolean isFuel(ItemStack stack);
}
