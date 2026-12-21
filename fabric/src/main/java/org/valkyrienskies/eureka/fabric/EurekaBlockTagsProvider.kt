package org.valkyrienskies.eureka.fabric

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider
import net.minecraft.core.HolderLookup
import net.minecraft.tags.BlockTags
import org.valkyrienskies.eureka.EurekaBlocks
import org.valkyrienskies.eureka.util.eurekaBlockKey
import java.util.concurrent.CompletableFuture

class EurekaBlockTagsProvider(output: FabricPackOutput, registriesFuture: CompletableFuture<HolderLookup.Provider>) :
    FabricTagsProvider.BlockTagsProvider(output, registriesFuture) {
    override fun addTags(arg: HolderLookup.Provider) {
        builder(BlockTags.WOOL)
            .add(eurekaBlockKey(EurekaBlocks.BALLOON.name))
            .add(eurekaBlockKey(EurekaBlocks.WHITE_BALLOON.name))
            .add(eurekaBlockKey(EurekaBlocks.LIGHT_GRAY_BALLOON.name))
            .add(eurekaBlockKey(EurekaBlocks.GRAY_BALLOON.name))
            .add(eurekaBlockKey(EurekaBlocks.BLACK_BALLOON.name))
            .add(eurekaBlockKey(EurekaBlocks.RED_BALLOON.name))
            .add(eurekaBlockKey(EurekaBlocks.ORANGE_BALLOON.name))
            .add(eurekaBlockKey(EurekaBlocks.YELLOW_BALLOON.name))
            .add(eurekaBlockKey(EurekaBlocks.LIME_BALLOON.name))
            .add(eurekaBlockKey(EurekaBlocks.GREEN_BALLOON.name))
            .add(eurekaBlockKey(EurekaBlocks.LIGHT_BLUE_BALLOON.name))
            .add(eurekaBlockKey(EurekaBlocks.CYAN_BALLOON.name))
            .add(eurekaBlockKey(EurekaBlocks.BLUE_BALLOON.name))
            .add(eurekaBlockKey(EurekaBlocks.PURPLE_BALLOON.name))
            .add(eurekaBlockKey(EurekaBlocks.MAGENTA_BALLOON.name))
            .add(eurekaBlockKey(EurekaBlocks.PINK_BALLOON.name))
            .add(eurekaBlockKey(EurekaBlocks.BROWN_BALLOON.name))
            .add(eurekaBlockKey(EurekaBlocks.FLOATER.name))

        builder(BlockTags.PLANKS)
            .add(eurekaBlockKey(EurekaBlocks.OAK_SHIP_HELM.name))
            .add(eurekaBlockKey(EurekaBlocks.SPRUCE_SHIP_HELM.name))
            .add(eurekaBlockKey(EurekaBlocks.BIRCH_SHIP_HELM.name))
            .add(eurekaBlockKey(EurekaBlocks.JUNGLE_SHIP_HELM.name))
            .add(eurekaBlockKey(EurekaBlocks.ACACIA_SHIP_HELM.name))
            .add(eurekaBlockKey(EurekaBlocks.DARK_OAK_SHIP_HELM.name))
            .add(eurekaBlockKey(EurekaBlocks.CRIMSON_SHIP_HELM.name))
            .add(eurekaBlockKey(EurekaBlocks.WARPED_SHIP_HELM.name))

        builder(BlockTags.MINEABLE_WITH_AXE)
            .add(eurekaBlockKey(EurekaBlocks.OAK_SHIP_HELM.name))
            .add(eurekaBlockKey(EurekaBlocks.SPRUCE_SHIP_HELM.name))
            .add(eurekaBlockKey(EurekaBlocks.BIRCH_SHIP_HELM.name))
            .add(eurekaBlockKey(EurekaBlocks.JUNGLE_SHIP_HELM.name))
            .add(eurekaBlockKey(EurekaBlocks.ACACIA_SHIP_HELM.name))
            .add(eurekaBlockKey(EurekaBlocks.DARK_OAK_SHIP_HELM.name))
            .add(eurekaBlockKey(EurekaBlocks.CRIMSON_SHIP_HELM.name))
            .add(eurekaBlockKey(EurekaBlocks.WARPED_SHIP_HELM.name))

        builder(BlockTags.MINEABLE_WITH_PICKAXE)
            .add(eurekaBlockKey(EurekaBlocks.ANCHOR.name))
            .add(eurekaBlockKey(EurekaBlocks.ENGINE.name))
            .add(eurekaBlockKey(EurekaBlocks.BALLAST.name))
    }
}
