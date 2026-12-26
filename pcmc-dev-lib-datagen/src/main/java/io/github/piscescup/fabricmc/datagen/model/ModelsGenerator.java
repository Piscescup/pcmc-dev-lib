package io.github.piscescup.fabricmc.datagen.model;

import io.github.piscescup.fabricmc.api.model.BlockModelSpec;
import io.github.piscescup.fabricmc.api.model.ItemModelSpec;
import io.github.piscescup.fabricmc.store.model.ReadableModelsHolder;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.data.models.model.TexturedModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.DataProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import java.util.List;
import java.util.function.Consumer;

import static net.minecraft.client.data.models.BlockModelGenerators.createBooleanModelDispatch;
import static net.minecraft.client.data.models.BlockModelGenerators.createSimpleBlock;
import static net.minecraft.client.data.models.BlockModelGenerators.plainVariant;

/** Adapts common declarations to the client generators. Both passes share Minecraft's output collectors. */
@Environment(EnvType.CLIENT)
public final class ModelsGenerator extends FabricModelProvider {
    private final ReadableModelsHolder models;
    private final List<Consumer<BlockModelGenerators>> blocks;
    private final List<Consumer<ItemModelGenerators>> items;

    /** Keep client-only types out of the common collector's bytecode signatures. */
    public static DataProvider create(FabricPackOutput output, ReadableModelsHolder models,
                                      List<Consumer<ModelGenerationContext>> contributors) {
        return new ModelsGenerator(output, models, contributors);
    }

    public ModelsGenerator(FabricPackOutput output, ReadableModelsHolder models,
                           List<Consumer<ModelGenerationContext>> contributors) {
        super(output);
        this.models = models;
        var context = new ModelGenerationContext();
        contributors.forEach(contributor -> contributor.accept(context));
        blocks = List.copyOf(context.blocks);
        items = List.copyOf(context.items);
    }

    @Override
    public void generateItemModels(ItemModelGenerators generator) {
        models.itemModels().forEach((item, spec) -> generateItem(generator, item, spec));
        items.forEach(callback -> callback.accept(generator));
    }

    private static void generateItem(ItemModelGenerators g, Item item, ItemModelSpec spec) {
        Identifier id = BuiltInRegistries.ITEM.getKey(item);
        Identifier model = switch (spec) {
            case ItemModelSpec.Flat(var template, var texture) -> {
                var parent = switch (template) {
                    case GENERATED -> ModelTemplates.FLAT_ITEM;
                    case HANDHELD -> ModelTemplates.FLAT_HANDHELD_ITEM;
                    case HANDHELD_ROD -> ModelTemplates.FLAT_HANDHELD_ROD_ITEM;
                };
                var sprite = texture.map(t -> new Material(t.resolve(id, "item")))
                    .orElseGet(() -> TextureMapping.getItemTexture(item));
                yield parent.create(item, TextureMapping.layer0(sprite), g.modelOutput);
            }
            case ItemModelSpec.Layered(var layers) -> {
                var sprites = layers.stream().map(t -> new Material(t.resolve(id, "item"))).toList();
                if (sprites.size() == 2) {
                    yield g.generateLayeredItem(item, sprites.get(0), sprites.get(1));
                }
                yield ModelTemplates.THREE_LAYERED_ITEM.create(item,
                    TextureMapping.layered(sprites.get(0), sprites.get(1), sprites.get(2)), g.modelOutput);
            }
            case ItemModelSpec.Existing(var existing) -> existing;
        };
        g.itemModelOutput.accept(item, ItemModelUtils.plainModel(model));
    }

    @Override
    public void generateBlockStateModels(BlockModelGenerators generator) {
        models.blockModels().forEach((block, spec) -> generateBlock(generator, block, spec));
        blocks.forEach(callback -> callback.accept(generator));
    }

    private void generateBlock(BlockModelGenerators g, Block block, BlockModelSpec spec) {
        Identifier id = BuiltInRegistries.BLOCK.getKey(block);
        Item item = models.blockItem(block);
        boolean defaultItem = !models.itemModels().containsKey(item);
        switch (spec) {
            case BlockModelSpec.CubeAll(var texture) -> g.createTrivialBlock(block, TexturedModel.CUBE.updateTexture(
                map -> texture.ifPresent(t -> map.put(TextureSlot.ALL, new Material(t.resolve(id, "block"))))
            ));
            case BlockModelSpec.CubeBottomTop(var bottom, var top, var side) ->
                g.createTrivialBlock(block, TexturedModel.CUBE_TOP_BOTTOM.updateTexture(map -> {
                    bottom.ifPresent(t -> map.put(TextureSlot.BOTTOM, new Material(t.resolve(id, "block"))));
                    top.ifPresent(t -> map.put(TextureSlot.TOP, new Material(t.resolve(id, "block"))));
                    side.ifPresent(t -> map.put(TextureSlot.SIDE, new Material(t.resolve(id, "block"))));
                }));
            case BlockModelSpec.Column(var rotated, var side, var end) -> {
                var column = TexturedModel.COLUMN.updateTexture(map -> {
                    side.ifPresent(t -> map.put(TextureSlot.SIDE, new Material(t.resolve(id, "block"))));
                    end.ifPresent(t -> map.put(TextureSlot.END, new Material(t.resolve(id, "block"))));
                });
                if (rotated) g.createAxisAlignedPillarBlock(block, column);
                else g.createTrivialBlock(block, column);
            }
            case BlockModelSpec.BooleanCube(var property, var suffix) -> {
                var off = TexturedModel.CUBE.create(block, g.modelOutput);
                var on = g.createSuffixedVariant(block, suffix, ModelTemplates.CUBE_ALL, TextureMapping::cube);
                var variants = createBooleanModelDispatch(property, plainVariant(on), plainVariant(off));
                g.blockStateOutput.accept(MultiVariantGenerator.dispatch(block).with(variants));
            }
            case BlockModelSpec.Cross(var texture) -> {
                var sprite = texture.map(t -> new Material(t.resolve(id, "block")))
                    .orElseGet(() -> TextureMapping.getBlockTexture(block));
                g.createCrossBlock(block, BlockModelGenerators.PlantType.NOT_TINTED, TextureMapping.cross(sprite));
                if (defaultItem) {
                    var flat = ModelTemplates.FLAT_ITEM.create(item, TextureMapping.layer0(sprite), g.modelOutput);
                    g.registerSimpleItemModel(item, flat);
                }
                return;
            }
            case BlockModelSpec.Existing(var model) -> {
                g.blockStateOutput.accept(createSimpleBlock(block, plainVariant(model)));
                if (defaultItem) g.registerSimpleItemModel(item, model);
                return;
            }
        }
        // Fabric supplies the normal BlockItem definition after both passes. A custom item
        // factory can instead produce a plain Item, for which there is no such fallback.
        if (defaultItem && !(item instanceof BlockItem)) {
            g.registerSimpleItemModel(item, ModelLocationUtils.getModelLocation(block));
        }
    }
}
