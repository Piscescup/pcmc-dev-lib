package io.github.piscescup.fabricmc.store;

import io.github.piscescup.fabricmc.api.model.BlockModelSpec;
import io.github.piscescup.fabricmc.api.model.ItemModelSpec;
import io.github.piscescup.fabricmc.store.model.ReadableModelsHolder;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

final class MutableModelsHolder implements ReadableModelsHolder {
    private final Map<Item, ItemModelSpec> items = new LinkedHashMap<>();
    private final Map<Block, BlockModelSpec> blocks = new LinkedHashMap<>();
    private final Map<Block, Item> blockItems = new LinkedHashMap<>();

    void add(Item item, ItemModelSpec spec) {
        if (items.putIfAbsent(Objects.requireNonNull(item), Objects.requireNonNull(spec)) != null) {
            throw new IllegalStateException("Duplicate item model for " + item);
        }
    }

    void add(Block block, Item item, BlockModelSpec spec) {
        Objects.requireNonNull(block, "block");
        Objects.requireNonNull(item, "item");
        Objects.requireNonNull(spec, "spec");
        if (spec instanceof BlockModelSpec.BooleanCube cube) {
            requireProperty(block, cube.property());
        } else if (spec instanceof BlockModelSpec.Column column && column.rotated()) {
            requireProperty(block, BlockStateProperties.AXIS);
        } else if (spec instanceof BlockModelSpec.FamilyMember member) {
            if (block == member.base()) {
                throw new IllegalArgumentException("A family member cannot be its own base: " + block);
            }
            if (!(block instanceof SlabBlock || block instanceof StairBlock || block instanceof WallBlock)) {
                throw new IllegalArgumentException("Expected a slab, stairs or wall for a family model, got " + block);
            }
        }
        if (blocks.putIfAbsent(block, spec) != null) {
            throw new IllegalStateException("Duplicate block model for " + block);
        }
        blockItems.put(block, item);
    }

    private static void requireProperty(Block block, Property<?> property) {
        if (!block.defaultBlockState().hasProperty(property)) {
            throw new IllegalArgumentException(block + " has no property " + property.getName());
        }
    }

    @Override
    public Map<Item, ItemModelSpec> itemModels() {
        return Collections.unmodifiableMap(items);
    }

    @Override
    public Map<Block, BlockModelSpec> blockModels() {
        return Collections.unmodifiableMap(blocks);
    }

    @Override
    public Item blockItem(Block block) {
        return blockItems.get(block);
    }
}
