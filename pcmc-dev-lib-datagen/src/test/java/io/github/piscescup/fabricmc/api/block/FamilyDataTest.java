package io.github.piscescup.fabricmc.api.block;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import io.github.piscescup.fabricmc.api.RegistrationMetadata;
import io.github.piscescup.fabricmc.api.block.FamilyData.Rule;
import io.github.piscescup.fabricmc.api.loot.BlockLootSpec;
import io.github.piscescup.fabricmc.api.loot.LootTables;
import io.github.piscescup.fabricmc.api.model.BlockModelSpec;
import io.github.piscescup.fabricmc.api.model.BlockModels;
import io.github.piscescup.fabricmc.api.model.ItemModelSpec;
import io.github.piscescup.fabricmc.api.recipe.RecipeRegisterFactory;
import io.github.piscescup.fabricmc.constants.MCLanguage;
import io.github.piscescup.fabricmc.datagen.loot.LootTablesGenerator;
import io.github.piscescup.fabricmc.datagen.recipe.RecipesGenerator;
import io.github.piscescup.fabricmc.store.RegistrationContext;
import net.minecraft.SharedConstants;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.Bootstrap;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import static io.github.piscescup.fabricmc.api.block.FamilyData.Rule.*;
import static org.junit.jupiter.api.Assertions.*;

class FamilyDataTest {
    private static HolderLookup.Provider lookup;

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        lookup = VanillaRegistries.createLookup();
    }

    @Test
    void presetsAndDerivedSelectionsAreIndependent() {
        var additions = new Rule[]{SHAPE_TAGS, SHAPE_TAGS};
        var custom = FamilyData.WOOD.with(additions);
        additions[0] = STONECUTTING;
        assertRules(FamilyData.DECORATION, MODELS, LOOT);
        assertRules(FamilyData.CUT_ONLY, MODELS, LOOT, STONECUTTING);
        assertRules(FamilyData.WOOD, MODELS, LOOT, CRAFTING);
        assertRules(FamilyData.STONE, MODELS, LOOT, CRAFTING, STONECUTTING);
        assertRules(custom, MODELS, LOOT, CRAFTING, SHAPE_TAGS);
        assertRules(FamilyData.of(CRAFTING, CRAFTING), CRAFTING);
    }

    private static void assertRules(FamilyData data, Rule... expected) {
        var actual = EnumSet.allOf(Rule.class);
        actual.removeIf(rule -> !data.includes(rule));
        assertEquals(Set.of(expected), actual);
    }

    @Test
    void metadataHasTypedAccessAndReadOnlyListsOfTheSelectedMembers() {
        var id = Identifier.parse("family_snapshot:limestone");
        var context = RegistrationContext.of(id.getNamespace());
        var slab = (SlabBlock) Blocks.STONE_BRICK_SLAB;
        var stairs = (StairBlock) Blocks.STONE_BRICK_STAIRS;
        var wall = (WallBlock) Blocks.STONE_BRICK_WALL;
        var members = new ArrayList<BlockPostRegistrable<?>>();
        members.add(new Member(context, "steps", stairs, Items.PAPER));
        members.add(new Member(context, "slab", slab, slab.asItem()));
        var partial = new BlockFamilyMetadata<>(id, Blocks.STONE_BRICKS, slab, stairs, null, members);
        members.add(new Member(context, "wall", wall, wall.asItem()));
        var full = new BlockFamilyMetadata<>(id, Blocks.STONE_BRICKS, slab, stairs, wall, members);
        members.clear();

        assertSame(Blocks.STONE_BRICKS, partial.base());
        assertSame(slab, partial.slab());
        assertSame(stairs, partial.stairs());
        assertSame(wall, full.wall());
        assertEquals(List.of(stairs, slab), partial.variantBlocks());
        assertEquals(List.of(Items.PAPER, slab.asItem()), partial.variantItems());
        assertEquals(List.of(stairs, slab, wall), full.variantBlocks());
        assertThrows(UnsupportedOperationException.class, () -> partial.variantItems().clear());
        assertThrows(UnsupportedOperationException.class, () -> full.variantBlocks().clear());
        assertEquals("Block family 'family_snapshot:limestone' has no wall. Add .wall() before .register().",
            assertThrows(IllegalStateException.class, partial::wall).getMessage());
    }

    @Test
    void partialFamiliesOnlyContributeSelectedRulesAndMembersInOrder() {
        for (int mask = 1; mask < 1 << Rule.values().length; mask++) {
            var selected = EnumSet.noneOf(Rule.class);
            for (Rule rule : Rule.values()) {
                if ((mask & (1 << rule.ordinal())) != 0) selected.add(rule);
            }
            var data = FamilyData.of(selected.iterator().next(), selected.toArray(Rule[]::new));
            var id = Identifier.parse("family_rules_" + mask + ":limestone");
            var context = RegistrationContext.of(id.getNamespace());
            var blocks = List.of(Blocks.STONE_BRICK_STAIRS, Blocks.STONE_BRICK_SLAB);
            data.collect(id, Blocks.STONE_BRICKS, List.of(
                new Member(context, "steps", blocks.getFirst(), Items.PAPER),
                new Member(context, "slab", blocks.getLast(), Items.STONE_BRICK_SLAB)));

            assertIterableEquals(selected.contains(MODELS) ? blocks : List.of(), context.models().blockModels().keySet());
            assertIterableEquals(selected.contains(LOOT) ? blocks : List.of(), context.lootTables().blockLootTables().keySet());
            int recipes = (selected.contains(CRAFTING) ? 2 : 0) + (selected.contains(STONECUTTING) ? 2 : 0);
            assertEquals(recipes, context.recipes().recipes().size());
            var tags = context.tagKeys().getTagCollectors(Registries.BLOCK);
            assertEquals(selected.contains(SHAPE_TAGS) ? 2 : 0, tags.size());
            if (selected.contains(SHAPE_TAGS)) {
                assertEquals(BlockTags.STAIRS, tags.getFirst().tagKey());
                assertEquals(Set.of(blocks.getFirst()), tags.getFirst().includeEntries());
                assertEquals(BlockTags.SLABS, tags.getLast().tagKey());
                assertEquals(Set.of(blocks.getLast()), tags.getLast().includeEntries());
            }
        }
    }

    @Test
    void stoneRecipesAndDropsUseTheRealItemsAndTheBaseUnlock() {
        var context = RegistrationContext.of("family_stone");
        var slab = new Member(context, "slab", Blocks.STONE_BRICK_SLAB, Items.STONE_BRICK_SLAB);
        var stairs = new Member(context, "steps", Blocks.STONE_BRICK_STAIRS, Items.PAPER);
        var wall = new Member(context, "wall", Blocks.STONE_BRICK_WALL, Items.STONE_BRICK_WALL);
        FamilyData.STONE.with(SHAPE_TAGS).collect(Identifier.parse("family_stone:bricks"), Blocks.STONE_BRICKS,
            List.of(slab, stairs, wall));
        assertEquals(new BlockModelSpec.FamilyMember(Blocks.STONE_BRICKS),
            context.models().blockModels().get(stairs.get()));
        assertSame(Items.PAPER, context.models().blockItem(stairs.get()));
        assertEquals(BlockTags.WALLS, context.tagKeys().getTagCollectors(Registries.BLOCK).getLast().tagKey());

        var capture = new Capture();
        new RecipesGenerator(null, CompletableFuture.completedFuture(lookup), context.recipes()) {
            void generate() {
                createRecipeProvider(lookup, capture).buildRecipes();
            }
        }.generate();
        assertIterableEquals(List.of("slab", "slab_from_stone_bricks_stonecutting",
            "steps", "steps_from_stone_bricks_stonecutting", "wall", "wall_from_stone_bricks_stonecutting"),
            capture.recipes.keySet());
        capture.check("slab", "stone_brick_slab", 6, 2, "###");
        capture.check("steps", "paper", 4, 1, "#  ", "## ", "###");
        capture.check("wall", "stone_brick_wall", 6, 1, "###", "###");

        var entry = lootEntry(context, slab.get());
        assertEquals("minecraft:stone_brick_slab", entry.get("name").getAsString());
        var setCount = entry.getAsJsonArray("functions").get(0).getAsJsonObject();
        assertEquals(2, setCount.get("count").getAsInt());
        assertEquals("double", setCount.getAsJsonArray("conditions").get(0).getAsJsonObject()
            .getAsJsonObject("properties").get("type").getAsString());
        assertEquals("minecraft:paper", lootEntry(context, stairs.get()).get("name").getAsString());
        assertEquals("minecraft:stone_brick_wall", lootEntry(context, wall.get()).get("name").getAsString());
    }

    private static JsonObject lootEntry(RegistrationContext context, Block block) {
        var provider = new LootTablesGenerator(null, CompletableFuture.completedFuture(lookup), context.lootTables(),
            List.of());
        var table = context.lootTables().blockLootTables().get(block).apply(provider)
            .setParamSet(LootContextParamSets.BLOCK).build();
        return LootTable.DIRECT_CODEC.encodeStart(lookup.createSerializationContext(JsonOps.INSTANCE), table)
            .getOrThrow().getAsJsonObject().getAsJsonArray("pools").get(0).getAsJsonObject()
            .getAsJsonArray("entries").get(0).getAsJsonObject();
    }

    @Test
    void onlyRecipeRulesRequireABaseItem() {
        var id = Identifier.parse("family_no_item:fire");
        var context = RegistrationContext.of(id.getNamespace());
        var slab = new Member(context, "slab", Blocks.STONE_BRICK_SLAB, Items.STONE_BRICK_SLAB);
        for (var data : List.of(FamilyData.WOOD, FamilyData.CUT_ONLY)) {
            var error = assertThrows(IllegalArgumentException.class, () -> data.collect(id, Blocks.FIRE, List.of(slab)));
            assertTrue(error.getMessage().contains("minecraft:fire"));
            assertTrue(error.getMessage().contains(id.toString()));
        }
        FamilyData.DECORATION.collect(id, Blocks.FIRE, List.of(slab));
        assertEquals(1, context.models().blockModels().size());
        assertTrue(context.recipes().recipes().isEmpty());
    }

    @Test
    void aConflictInALaterMemberDoesNotPublishEarlierDeclarations() {
        for (String conflict : List.of("model", "loot", "recipe", "internal")) {
            var id = Identifier.parse("family_duplicate_" + conflict + ":stone");
            var context = RegistrationContext.of(id.getNamespace());
            var slab = new Member(context, "slab", Blocks.STONE_BRICK_SLAB, Items.STONE_BRICK_SLAB);
            String path = conflict.equals("internal") ? "slab_from_stone_stonecutting" : "wall";
            var wall = new Member(context, path, Blocks.STONE_BRICK_WALL, Items.STONE_BRICK_WALL);
            switch (conflict) {
                case "model" -> wall.model(BlockModels.cubeAll());
                case "loot" -> wall.loot(LootTables.empty());
                case "recipe" -> RecipeRegisterFactory.ofNamespace(context.modId())
                    .shaped("wall_from_stone_stonecutting", RecipeCategory.MISC, Items.PAPER).register();
            }
            assertThrows(IllegalStateException.class, () -> FamilyData.STONE.with(SHAPE_TAGS)
                .collect(id, Blocks.STONE, List.of(slab, wall)));
            assertEquals(conflict.equals("model") ? 1 : 0, context.models().blockModels().size());
            assertEquals(conflict.equals("loot") ? 1 : 0, context.lootTables().blockLootTables().size());
            assertEquals(conflict.equals("recipe") ? 1 : 0, context.recipes().recipes().size());
            assertTrue(context.tagKeys().registries().isEmpty());
        }
    }

    private static final class Capture implements RecipeOutput {
        private final Map<String, JsonObject> recipes = new LinkedHashMap<>();

        @Override
        public void accept(ResourceKey<Recipe<?>> id, Recipe<?> recipe, AdvancementHolder advancement) {
            assertEquals("family_stone", id.identifier().getNamespace());
            var ops = lookup.createSerializationContext(JsonOps.INSTANCE);
            var json = Recipe.CODEC.encodeStart(ops, recipe).getOrThrow().getAsJsonObject();
            assertNull(recipes.put(id.identifier().getPath(), json));
            var criteria = Advancement.CODEC.encodeStart(ops, advancement.value()).getOrThrow()
                .getAsJsonObject().getAsJsonObject("criteria");
            var unlock = criteria.getAsJsonObject("has_stone_bricks").getAsJsonObject("conditions")
                .getAsJsonArray("items").get(0).getAsJsonObject();
            assertEquals("minecraft:stone_bricks", unlock.get("items").getAsString());
        }

        void check(String path, String item, int crafted, int cut, String... rows) {
            var crafting = recipes.get(path);
            var cutting = recipes.get(path + "_from_stone_bricks_stonecutting");
            var pattern = crafting.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList();
            assertEquals(List.of(rows), pattern);
            assertEquals("minecraft:stone_bricks", crafting.getAsJsonObject("key").get("#").getAsString());
            assertEquals("minecraft:stone_bricks", cutting.get("ingredient").getAsString());
            for (var recipe : List.of(crafting, cutting)) {
                var result = recipe.getAsJsonObject("result");
                assertEquals("minecraft:" + item, result.get("id").getAsString());
                assertEquals(recipe == crafting ? crafted : cut, result.has("count") ? result.get("count").getAsInt() : 1);
            }
        }

        @Override public Advancement.Builder advancement() { return Advancement.Builder.recipeAdvancement(); }
        @Override public void includeRootAdvancement() {}
    }

    /** Stand-ins let the test exercise native data providers without modifying frozen vanilla registries. */
    private record Member(RegistrationContext data, String path, Block block, Item blockItem)
        implements BlockPostRegistrable<Block> {
        @Override public Identifier blockItemId() { return BuiltInRegistries.ITEM.getKey(blockItem); }

        @Override
        public RegistrationMetadata<Block, Block> registrationMetadata() {
            var id = Identifier.fromNamespaceAndPath(data.modId(), path);
            return new RegistrationMetadata<>(ResourceKey.create(Registries.BLOCK, id), block);
        }

        @Override public Member model(BlockModelSpec model) { data.addBlockModel(block, blockItem, model); return this; }
        @Override public Member loot(BlockLootSpec loot) { data.addBlockLoot(block, blockItem, loot); return this; }
        @Override public Member itemModel(ItemModelSpec model) { throw new AssertionError(); }
        @Override public Member translate(MCLanguage lang, String text) { throw new AssertionError(); }
        @Override public Member collectsTo(Collection<? super Block> collection) { throw new AssertionError(); }
    }
}
