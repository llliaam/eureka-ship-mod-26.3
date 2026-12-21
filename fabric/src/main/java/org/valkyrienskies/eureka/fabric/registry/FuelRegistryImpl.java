package org.valkyrienskies.eureka.fabric.registry;

import java.util.Optional;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.context.ContextKeySet;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;
import org.valkyrienskies.eureka.registry.FuelRegistry;
import org.valkyrienskies.mod.common.ValkyrienSkiesMod;

public class FuelRegistryImpl extends FuelRegistry {
    private static final ContextKeySet FURNACE = new ContextKeySet.Builder().required(LootContextParams.BLOCK_STATE).build();

    public FuelRegistryImpl() {
        INSTANCE = this;
    }

    @Override
    public int get(ItemStack stack) {
        if (!isFuel(stack)) return 0;
        final MinecraftServer server = ValkyrienSkiesMod.INSTANCE.getCurrentServer();
        if (server == null) return 0;
        // The burn time may depend on the block that burns the fuel (it is halved in smokers), use the plain furnace
        final LootContext context = new LootContext.Builder(
            new LootParams.Builder(server.overworld())
                .withParameter(LootContextParams.BLOCK_STATE, Blocks.FURNACE.defaultBlockState())
                .create(FURNACE)
        ).create(Optional.empty());
        return ResolvableInt.getFromItem(stack, DataComponents.COOKING_FUEL, CookingFuel::burnTime, context, 0);
    }

    @Override
    public boolean isFuel(ItemStack stack) {
        return stack.has(DataComponents.COOKING_FUEL);
    }
}
