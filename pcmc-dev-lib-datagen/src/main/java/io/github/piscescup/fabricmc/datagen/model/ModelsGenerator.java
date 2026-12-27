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
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;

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
            case BlockModelSpec.CubeAll cube ->
                g.createTrivialBlock(block, b -> TexturedModel.createAllSame(cubeTexture(b, cube)));
            case BlockModelSpec.FamilyMember(var base) -> {
                generateFamilyMember(g, block, base, item, defaultItem);
                return;
            }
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

    private static Material cubeTexture(Block block, BlockModelSpec.CubeAll cube) {
        return cube.texture().map(t -> new Material(t.resolve(BuiltInRegistries.BLOCK.getKey(block), "block")))
            .orElseGet(() -> TextureMapping.getBlockTexture(block));
    }

    private void generateFamilyMember(BlockModelGenerators g, Block block, Block base, Item item, boolean defaultItem) {
        // g.family(base) would also emit the base model and blockstate. Only reference them here.
        var baseSpec = models.blockModels().get(base);
        var mapping = switch (baseSpec) {
            case BlockModelSpec.CubeAll cube -> TextureMapping.cube(cubeTexture(base, cube));
            case BlockModelSpec.Existing _ -> TextureMapping.cube(base);
            case null -> TextureMapping.cube(base);
            default -> throw new IllegalArgumentException("Family model for " + block
                + " needs a single texture from " + base + ". Use BlockModels.cubeAll() or supply custom models.");
        };
        switch (block) {
            case SlabBlock slab -> {
                var bottom = ModelTemplates.SLAB_BOTTOM.create(slab, mapping, g.modelOutput);
                var top = ModelTemplates.SLAB_TOP.create(slab, mapping, g.modelOutput);
                var full = baseSpec instanceof BlockModelSpec.Existing(var model)
                    ? model : ModelLocationUtils.getModelLocation(base);
                g.blockStateOutput.accept(BlockModelGenerators.createSlab(slab,
                    plainVariant(bottom), plainVariant(top), plainVariant(full)));
                if (defaultItem) g.registerSimpleItemModel(item, bottom);
            }
            case StairBlock stairs -> {
                var inner = ModelTemplates.STAIRS_INNER.create(stairs, mapping, g.modelOutput);
                var straight = ModelTemplates.STAIRS_STRAIGHT.create(stairs, mapping, g.modelOutput);
                var outer = ModelTemplates.STAIRS_OUTER.create(stairs, mapping, g.modelOutput);
                g.blockStateOutput.accept(BlockModelGenerators.createStairs(stairs,
                    plainVariant(inner), plainVariant(straight), plainVariant(outer)));
                if (defaultItem) g.registerSimpleItemModel(item, straight);
            }
            case WallBlock wall -> {
                var post = ModelTemplates.WALL_POST.create(wall, mapping, g.modelOutput);
                var low = ModelTemplates.WALL_LOW_SIDE.create(wall, mapping, g.modelOutput);
                var high = ModelTemplates.WALL_TALL_SIDE.create(wall, mapping, g.modelOutput);
                g.blockStateOutput.accept(BlockModelGenerators.createWall(wall,
                    plainVariant(post), plainVariant(low), plainVariant(high)));
                if (defaultItem) {
                    var inventory = ModelTemplates.WALL_INVENTORY.create(wall, mapping, g.modelOutput);
                    g.registerSimpleItemModel(item, inventory);
                }
            }
            default -> throw new IllegalArgumentException("Expected a slab, stairs or wall for a family model, got " + block);
        }
    }
}
