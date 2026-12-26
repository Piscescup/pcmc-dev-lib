package io.github.piscescup.fabricmc.store.model;

import io.github.piscescup.fabricmc.api.model.BlockModelSpec;
import io.github.piscescup.fabricmc.api.model.ItemModelSpec;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import java.util.Map;

/** Read-only declarations for one mod. A block and its inventory item can have different IDs. */
public interface ReadableModelsHolder {
    ReadableModelsHolder EMPTY = new ReadableModelsHolder() {
        @Override public Map<Item, ItemModelSpec> itemModels() { return Map.of(); }
        @Override public Map<Block, BlockModelSpec> blockModels() { return Map.of(); }
    };

    Map<Item, ItemModelSpec> itemModels();

    Map<Block, BlockModelSpec> blockModels();

    default Item blockItem(Block block) {
        return block.asItem();
    }
}
