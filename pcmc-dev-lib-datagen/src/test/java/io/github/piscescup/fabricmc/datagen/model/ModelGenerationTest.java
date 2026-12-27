package io.github.piscescup.fabricmc.datagen.model;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import io.github.piscescup.fabricmc.api.model.BlockModels;
import io.github.piscescup.fabricmc.api.model.ItemModels;
import io.github.piscescup.fabricmc.store.RegistrationContext;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.SharedConstants;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ItemModelOutput;
import net.minecraft.client.data.models.model.ModelInstance;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelDispatcher;
import net.minecraft.client.renderer.item.ClientItem;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

class ModelGenerationTest {
    private final Map<Identifier, JsonObject> geometry = new HashMap<>();
    private final Map<Block, JsonObject> states = new HashMap<>();
    private final Map<Item, Identifier> definitions = new HashMap<>();
    private final ItemModelOutput itemOutput = new ItemModelOutput() {
        @Override
        public void accept(Item item, ItemModel.Unbaked model, ClientItem.Properties properties) {
            var plain = assertInstanceOf(CuboidItemModelWrapper.Unbaked.class, model);
            assertNull(definitions.put(item, plain.model()), () -> "Duplicate item " + item);
        }

        @Override
        public void copy(Item donor, Item acceptor) {
            fail("Unexpected copy");
        }
    };

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private void model(Identifier key, ModelInstance model) {
        assertNull(geometry.put(key, model.get().getAsJsonObject()), () -> "Duplicate model " + key);
    }

    private JsonObject textures(String id) {
        return geometry.get(Identifier.parse(id)).getAsJsonObject("textures");
    }

    private JsonObject variants(Block block) {
        return states.get(block).getAsJsonObject("variants");
    }

    private void generateWithCallbacks(RegistrationContext data) {
        List<String> order = new ArrayList<>();
        generate(data, List.of(
            context -> context.blocks(blocks -> {
                assertTrue(states.keySet().containsAll(data.models().blockModels().keySet()));
                blocks.createTrivialCube(Blocks.SANDSTONE);
                order.add("blocks");
            }),
            context -> context.items(items -> {
                assertTrue(definitions.keySet().containsAll(data.models().itemModels().keySet()));
                items.generateFlatItem(Items.COAL, ModelTemplates.FLAT_ITEM);
                order.add("items");
            }).items(items -> order.add("last"))
        ));
        assertEquals(List.of("blocks", "items", "last"), order);
    }

    private void generate(RegistrationContext data, List<Consumer<ModelGenerationContext>> callbacks) {
        var generator = new ModelsGenerator(new FabricPackOutput(null, Path.of("."), false), data.models(), callbacks);
        generator.generateBlockStateModels(new BlockModelGenerators(state -> {
            var json = BlockStateModelDispatcher.CODEC.encodeStart(JsonOps.INSTANCE, state.create()).getOrThrow();
            assertNull(states.put(state.block(), json.getAsJsonObject()), () -> "Duplicate state " + state.block());
        }, itemOutput, this::model));
        generator.generateItemModels(new ItemModelGenerators(itemOutput, this::model));
    }

    @Test
    void flatAndLayeredItemsUseTheRequestedSpritesAndExistingOnlyWritesAnItemDefinition() {
        var data = RegistrationContext.of("item_models");
        var flat = ItemModels.generated();
        data.addItemModel(Items.DIAMOND, flat);
        data.addItemModel(Items.EMERALD, flat.texture("gem/green"));
        data.addItemModel(Items.STICK, ItemModels.handheld().texture(Identifier.parse("other:item/rod")));
        data.addItemModel(Items.FISHING_ROD, ItemModels.handheldRod());
        data.addItemModel(Items.GOLD_INGOT, ItemModels.layered("base", "other:item/shine"));
        data.addItemModel(Items.BOOK, ItemModels.layered("cover", "paper", "gilt"));
        data.addItemModel(Items.PAPER, ItemModels.existing(Identifier.parse("custom:item/letter")));
        generateWithCallbacks(data);
        assertEquals("minecraft:item/diamond", textures("item/diamond").get("layer0").getAsString());
        assertEquals("minecraft:item/gem/green", textures("item/emerald").get("layer0").getAsString());
        assertEquals("other:item/rod", textures("item/stick").get("layer0").getAsString());
        assertEquals("minecraft:item/handheld", geometry.get(definitions.get(Items.STICK)).get("parent").getAsString());
        assertEquals("minecraft:item/handheld_rod", geometry.get(definitions.get(Items.FISHING_ROD)).get("parent").getAsString());
        assertEquals("other:item/shine", textures("item/gold_ingot").get("layer1").getAsString());
        assertEquals("minecraft:item/gilt", textures("item/book").get("layer2").getAsString());
        assertEquals(Identifier.parse("custom:item/letter"), definitions.get(Items.PAPER));
        assertFalse(geometry.containsKey(definitions.get(Items.PAPER)));
        assertFalse(geometry.containsKey(Identifier.parse("item/paper")));
    }

    @Test
    void columnsSwitchesAndCrossesCanGenerateSeveralResourcesAndOverrideTheInventoryItem() {
        var data = RegistrationContext.of("block_models");
        data.addBlockModel(Blocks.STONE, Items.STONE, BlockModels.cubeAll().texture("rock"));
        data.addBlockModel(Blocks.BASALT, Items.BASALT, BlockModels.column().side("stripe").end("cap"));
        data.addBlockModel(Blocks.OAK_LOG, Items.OAK_LOG, BlockModels.rotatedPillar());
        data.addBlockModel(Blocks.DIRT, Items.DIRT, BlockModels.cubeBottomTop().top("grass").bottom("soil"));
        data.addBlockModel(Blocks.REDSTONE_LAMP, Items.REDSTONE_LAMP,
            BlockModels.booleanCube(BlockStateProperties.LIT, "_on"));
        data.addBlockModel(Blocks.POPPY, Items.POPPY, BlockModels.cross().texture("flower"));
        data.addBlockModel(Blocks.GLASS, Items.GLASS, BlockModels.existing(Identifier.parse("pack:block/windows")));
        data.addBlockModel(Blocks.OBSIDIAN, Items.PAPER, BlockModels.cubeAll());
        data.addBlockModel(Blocks.DANDELION, Items.DANDELION, BlockModels.cross());
        data.addItemModel(Items.DANDELION, ItemModels.existing(Identifier.parse("pack:item/flower")));
        generateWithCallbacks(data);
        assertEquals("minecraft:block/rock", textures("block/stone").get("all").getAsString());
        assertEquals("minecraft:block/cap", textures("block/basalt").get("end").getAsString());
        assertEquals("minecraft:block/stripe", textures("block/basalt").get("side").getAsString());
        assertEquals(Set.of("axis=x", "axis=y", "axis=z"), variants(Blocks.OAK_LOG).keySet());
        assertEquals("minecraft:block/grass", textures("block/dirt").get("top").getAsString());
        assertEquals("minecraft:block/dirt_side", textures("block/dirt").get("side").getAsString());
        var lamp = variants(Blocks.REDSTONE_LAMP);
        assertEquals("minecraft:block/redstone_lamp", lamp.getAsJsonObject("lit=false").get("model").getAsString());
        assertEquals("minecraft:block/redstone_lamp_on", lamp.getAsJsonObject("lit=true").get("model").getAsString());
        assertEquals("minecraft:block/redstone_lamp_on", textures("block/redstone_lamp_on").get("all").getAsString());
        assertEquals("minecraft:block/flower", textures("item/poppy").get("layer0").getAsString());
        assertEquals(textures("item/poppy").get("layer0"), textures("block/poppy").get("cross"));
        assertEquals(Identifier.parse("pack:block/windows"), definitions.get(Items.GLASS));
        assertFalse(geometry.containsKey(Identifier.parse("block/glass")));
        assertEquals(Identifier.parse("block/obsidian"), definitions.get(Items.PAPER));
        assertEquals(Identifier.parse("pack:item/flower"), definitions.get(Items.DANDELION));
        assertFalse(geometry.containsKey(Identifier.parse("item/dandelion")));
    }

    @Test
    void familyUsesTheBaseSpriteAndModelWithoutGeneratingTheBase() {
        var data = RegistrationContext.of("family_models");
        var member = BlockModels.familyMember(Blocks.STONE_BRICKS);
        data.addBlockModel(Blocks.STONE_BRICK_SLAB, Items.STONE_BRICK_SLAB, member);
        data.addBlockModel(Blocks.STONE_BRICK_STAIRS, Items.STONE_BRICK_STAIRS, member);
        data.addBlockModel(Blocks.STONE_BRICK_WALL, Items.STONE_BRICK_WALL, member);
        generate(data, List.of());

        assertEquals(Set.of(Blocks.STONE_BRICK_SLAB, Blocks.STONE_BRICK_STAIRS, Blocks.STONE_BRICK_WALL), states.keySet());
        assertEquals(9, geometry.size());
        assertFalse(geometry.containsKey(Identifier.parse("block/stone_bricks")));
        geometry.forEach((id, model) -> {
            var textures = model.getAsJsonObject("textures");
            assertEquals(id.getPath().contains("_wall") ? Set.of("wall") : Set.of("top", "bottom", "side"), textures.keySet());
            textures.asMap().values().forEach(sprite -> assertEquals("minecraft:block/stone_bricks", sprite.getAsString()));
        });
        var slab = variants(Blocks.STONE_BRICK_SLAB);
        assertEquals("minecraft:block/stone_brick_slab", slab.getAsJsonObject("type=bottom").get("model").getAsString());
        assertEquals("minecraft:block/stone_brick_slab_top", slab.getAsJsonObject("type=top").get("model").getAsString());
        assertEquals("minecraft:block/stone_bricks", slab.getAsJsonObject("type=double").get("model").getAsString());
        var stairs = variants(Blocks.STONE_BRICK_STAIRS);
        assertEquals(40, stairs.size());
        stairs.asMap().forEach((key, variant) -> {
            String suffix = key.contains("inner") ? "_inner" : key.contains("outer") ? "_outer" : "";
            assertEquals("minecraft:block/stone_brick_stairs" + suffix, variant.getAsJsonObject().get("model").getAsString());
        });
        assertEquals(9, states.get(Blocks.STONE_BRICK_WALL).getAsJsonArray("multipart").size());
        assertEquals(Map.of(
            Items.STONE_BRICK_SLAB, Identifier.parse("block/stone_brick_slab"),
            Items.STONE_BRICK_STAIRS, Identifier.parse("block/stone_brick_stairs"),
            Items.STONE_BRICK_WALL, Identifier.parse("block/stone_brick_wall_inventory")
        ), definitions);
    }

    @Test
    void familyReadsLaterTextureOverridesAndUsesTheCollectedItemsAndExplicitItemModels() {
        var data = RegistrationContext.of("family_overrides");
        var member = BlockModels.familyMember(Blocks.STONE_BRICKS);
        data.addBlockModel(Blocks.STONE_BRICK_STAIRS, Items.PAPER, member);
        data.addBlockModel(Blocks.STONE_BRICK_WALL, Items.STONE_BRICK_WALL, member);
        data.addBlockModel(Blocks.STONE_BRICKS, Items.STONE_BRICKS, BlockModels.cubeAll().texture("pack:block/marble"));
        var customIcon = Identifier.parse("pack:item/icon");
        data.addItemModel(Items.STONE_BRICK_WALL, ItemModels.existing(customIcon));
        generate(data, List.of());

        assertEquals(Set.of(Blocks.STONE_BRICKS, Blocks.STONE_BRICK_STAIRS, Blocks.STONE_BRICK_WALL), states.keySet());
        assertEquals("pack:block/marble", textures("block/stone_bricks").get("all").getAsString());
        assertEquals("pack:block/marble", textures("block/stone_brick_stairs_inner").get("side").getAsString());
        assertEquals("pack:block/marble", textures("block/stone_brick_wall_side_tall").get("wall").getAsString());
        assertFalse(geometry.containsKey(Identifier.parse("block/stone_brick_wall_inventory")));
        assertEquals(Map.of(Items.PAPER, Identifier.parse("block/stone_brick_stairs"), Items.STONE_BRICK_WALL, customIcon),
            definitions);
    }

    @Test
    void doubleSlabUsesAnExistingBaseModelWithoutCopyingItsGeometry() {
        var data = RegistrationContext.of("family_existing_base");
        var existing = Identifier.parse("pack:block/custom_bricks");
        data.addBlockModel(Blocks.STONE_BRICKS, Items.STONE_BRICKS, BlockModels.existing(existing));
        data.addBlockModel(Blocks.STONE_BRICK_SLAB, Items.STONE_BRICK_SLAB, BlockModels.familyMember(Blocks.STONE_BRICKS));
        generate(data, List.of());
        assertEquals(Set.of(Identifier.parse("block/stone_brick_slab"), Identifier.parse("block/stone_brick_slab_top")),
            geometry.keySet());
        assertEquals(existing.toString(), variants(Blocks.STONE_BRICK_SLAB).getAsJsonObject("type=double").get("model").getAsString());
        assertEquals("minecraft:block/stone_bricks", textures("block/stone_brick_slab").get("top").getAsString());
    }

    @Test
    void familyRejectsInvalidTargetsAndIncompatibleBaseModels() {
        var data = RegistrationContext.of("family_invalid_models");
        assertThrows(NullPointerException.class, () -> BlockModels.familyMember(null));
        assertThrows(IllegalArgumentException.class, () -> data.addBlockModel(Blocks.STONE, Items.STONE,
            BlockModels.familyMember(Blocks.STONE_BRICKS)));
        assertThrows(IllegalArgumentException.class, () -> data.addBlockModel(Blocks.STONE_SLAB, Items.STONE_SLAB,
            BlockModels.familyMember(Blocks.STONE_SLAB)));
        assertTrue(data.models().blockModels().isEmpty());
        data.addBlockModel(Blocks.SANDSTONE_SLAB, Items.SANDSTONE_SLAB, BlockModels.familyMember(Blocks.SANDSTONE));
        data.addBlockModel(Blocks.SANDSTONE, Items.SANDSTONE, BlockModels.cubeBottomTop());
        var error = assertThrows(IllegalArgumentException.class, () -> generate(data, List.of()));
        assertTrue(error.getMessage().contains("single texture"));
    }

    @Test
    void invalidAndDuplicateDeclarationsLeaveTheFirstEntryIntact() {
        var data = RegistrationContext.of("model_checks");
        assertThrows(IllegalArgumentException.class, () -> ItemModels.layered("base"));
        assertThrows(IllegalArgumentException.class, () -> ItemModels.layered("a", "b", "c", "d"));
        assertThrows(IllegalArgumentException.class, () -> ItemModels.generated().texture("../invalid"));
        assertThrows(IllegalArgumentException.class, () -> BlockModels.cubeAll().texture("rock.png"));
        assertThrows(IllegalArgumentException.class, () -> BlockModels.booleanCube(BlockStateProperties.LIT, ""));
        assertThrows(IllegalArgumentException.class, () -> data.addBlockModel(Blocks.STONE, Items.STONE,
            BlockModels.booleanCube(BlockStateProperties.LIT, "_on")));
        assertThrows(IllegalArgumentException.class, () -> data.addBlockModel(Blocks.STONE, Items.STONE, BlockModels.rotatedPillar()));
        data.addBlockModel(Blocks.STONE, Items.STONE, BlockModels.cubeAll());
        assertThrows(IllegalStateException.class, () -> data.addBlockModel(Blocks.STONE, Items.PAPER, BlockModels.column()));
        assertSame(Items.STONE, data.models().blockItem(Blocks.STONE));
        data.addItemModel(Items.PAPER, ItemModels.generated());
        assertThrows(IllegalStateException.class, () -> data.addItemModel(Items.PAPER, ItemModels.handheld()));
        assertThrows(UnsupportedOperationException.class, () -> data.models().itemModels().clear());
        assertTrue(RegistrationContext.of("another_mod").models().itemModels().isEmpty());
    }
}
