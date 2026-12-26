package io.github.piscescup.fabricmc.api.loot;

import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.Objects;
import java.util.function.BiFunction;

/** Deferred block drops for {@code register().loot(LootTables.dropSelf()).get()}. */
public final class LootTables {
    private LootTables() {}

    public static BlockLootSpec dropSelf() {
        return (provider, block, item) -> provider.createSingleItemTable(item);
    }

    public static BlockLootSpec dropOther(ItemLike drop) {
        Objects.requireNonNull(drop, "drop");
        return (provider, block, item) -> provider.createSingleItemTable(drop);
    }

    /**
     * Vanilla ore behavior, including Silk Touch, Fortune and explosion decay.
     * The block must resolve to its associated item for the Silk Touch branch.
     */
    public static BlockLootSpec ore(Item drop) {
        Objects.requireNonNull(drop, "drop");
        return (provider, block, item) -> {
            // Vanilla looks up the Silk Touch drop through the block, even for a custom item factory.
            if (block.asItem() != item || item == Items.AIR) {
                throw new IllegalArgumentException("Silk Touch for " + block + " requires a linked BlockItem for "
                    + item + ". Use LootTables.custom(...) for an independent item.");
            }
            return provider.createOreDrop(block, drop);
        };
    }

    public static BlockLootSpec silkTouchOnly() {
        return (provider, block, item) -> provider.createSilkTouchOnlyTable(item);
    }

    /** Write a table with no pools for a block that intentionally drops nothing. */
    public static BlockLootSpec empty() {
        return (provider, block, item) -> BlockLootSubProvider.noDrop();
    }

    public static BlockLootSpec custom(BiFunction<BlockLootSubProvider, Block, LootTable.Builder> factory) {
        Objects.requireNonNull(factory, "factory");
        return (provider, block, item) -> factory.apply(provider, block);
    }
}
