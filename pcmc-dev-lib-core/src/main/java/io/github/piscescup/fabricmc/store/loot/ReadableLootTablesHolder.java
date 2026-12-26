package io.github.piscescup.fabricmc.store.loot;

import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.Map;
import java.util.function.Function;

/** Block drops bound to their registered block and inventory item. */
@FunctionalInterface
public interface ReadableLootTablesHolder {
    Map<Block, Function<BlockLootSubProvider, LootTable.Builder>> blockLootTables();
}
