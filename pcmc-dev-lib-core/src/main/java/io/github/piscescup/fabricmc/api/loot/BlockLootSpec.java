package io.github.piscescup.fabricmc.api.loot;

import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootTable;

/** Creates a fresh table during data generation, with the actual item registered alongside the block. */
@FunctionalInterface
public interface BlockLootSpec {
    LootTable.Builder create(BlockLootSubProvider provider, Block block, Item blockItem);
}
