package io.github.piscescup.fabricmc.datagen.recipe;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import io.github.piscescup.fabricmc.api.recipe.RecipeRegisterFactory;
import io.github.piscescup.fabricmc.api.recipe.RecipeRegistrable;
import io.github.piscescup.fabricmc.api.recipe.cooking.CookingRecipeRegistrable;
import io.github.piscescup.fabricmc.store.RegistrationContext;
import io.github.piscescup.fabricmc.store.recipe.RecipeGenerationContext;
import net.minecraft.SharedConstants;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.predicates.MinMaxBounds;
import net.minecraft.advancements.triggers.InventoryChangeTrigger;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.Bootstrap;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.crafting.SmokingRecipe;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static net.minecraft.data.recipes.RecipeCategory.MISC;
import static org.junit.jupiter.api.Assertions.*;

class RecipeGenerationTest {
    private static final RecipeRegisterFactory RECIPES = RecipeRegisterFactory.ofNamespace("example");
    private static HolderLookup.Provider registries;

    @BeforeAll
    static void loadItemComponents() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        registries = VanillaRegistries.createLookup();
        BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(registries).forEach(pending -> pending.apply());
    }

    @Test
    void stackOverloadsCaptureComponentsAndOnlyOverrideAnExplicitCount() {
        var paper = new ItemStack(Items.PAPER, 4);
        var name = Component.literal("Voucher");
        paper.set(DataComponents.CUSTOM_NAME, name);
        var original = RECIPES.shapeless("vouchers", MISC, paper);
        var override = RECIPES.shapeless("pair", MISC, paper, 2);
        assertEquals(4, paper.getCount());
        assertEquals(name, paper.get(DataComponents.CUSTOM_NAME));

        paper.setCount(7);
        paper.remove(DataComponents.CUSTOM_NAME);
        var result = generate(original.requires(Items.STRING).unlockedBy("has_string", Items.STRING)).result();
        assertEquals(Items.PAPER, result.item().value());
        assertEquals(4, result.count());
        assertEquals(name, result.get(DataComponents.CUSTOM_NAME));
        assertEquals(result.withCount(2), generate(override.requires(Items.STRING).unlockedBy("has_string", Items.STRING)).result());
    }

    @Test
    void emptyStacksAndInvalidResultCountsAreRejected() {
        assertThrows(IllegalStateException.class, () -> RECIPES.shapeless("empty", MISC, ItemStack.EMPTY));
        assertThrows(IllegalStateException.class, () -> RECIPES.shapeless("empty", MISC, ItemStack.EMPTY, 2));
        assertThrows(IllegalArgumentException.class, () -> RECIPES.shaped("empty", MISC, Items.PAPER, 0));
        assertThrows(IllegalArgumentException.class, () -> RECIPES.shapeless("negative", MISC, Items.PAPER, -1));
        assertThrows(IllegalArgumentException.class, () -> RECIPES.stonecutting("too_many", MISC, Items.PAPER, 100));
    }

    @Test
    void bothCraftingTypesResolveItemTagAndCustomConditionsInOrderOnEachSave() {
        var shaped = RECIPES.shaped("shaped", MISC, Items.PAPER)
            .define('W', ItemTags.WOOL).pattern("WW").showNotification(false);
        var shapeless = RECIPES.shapeless("shapeless", MISC, Items.PAPER)
            .requires(ItemTags.WOOL).requires(Items.STRING, 2);
        for (var recipe : List.<RecipeRegistrable<?>>of(shaped, shapeless)) {
            var contexts = new ArrayList<RecipeGenerationContext>();
            var raw = InventoryChangeTrigger.TriggerInstance.hasItems(Items.DIAMOND);
            recipe.unlockedBy("wool", ItemTags.WOOL, 4)
                .unlockedBy("paper", Items.PAPER)
                .unlockedBy("raw", raw)
                .unlockedBy("three", Items.STRING, 3)
                .unlockedBy("any_wool", ItemTags.WOOL)
                .unlockedBy("range", ItemTags.WOOL, MinMaxBounds.Ints.atLeast(2))
                .unlockedBy("bounded", Items.PAPER, MinMaxBounds.Ints.between(2, 8))
                .unlockedBy("custom", context -> {
                    contexts.add(context);
                    return context.provider().has(Items.EMERALD);
                });
            assertTrue(contexts.isEmpty());

            var saved = generate(recipe);
            assertEquals(List.of("has_the_recipe", "wool", "paper", "raw", "three", "any_wool", "range", "bounded", "custom"),
                saved.advancement.value().requirements().requirements().getFirst());
            assertSame(raw, saved.advancement.value().criteria().get("raw"));
            var criteria = saved.criteria();
            assertEquals("#minecraft:wool", item(criteria, "wool").get("items").getAsString());
            assertEquals(4, item(criteria, "wool").get("count").getAsInt());
            assertEquals(3, item(criteria, "three").get("count").getAsInt());
            assertFalse(item(criteria, "paper").has("count"));
            assertFalse(item(criteria, "any_wool").has("count"));
            assertEquals(2, item(criteria, "range").getAsJsonObject("count").get("min").getAsInt());
            assertEquals(8, item(criteria, "bounded").getAsJsonObject("count").get("max").getAsInt());
            assertEquals("minecraft:emerald", item(criteria, "custom").get("items").getAsString());
            assertEquals(saved.json(), generate(recipe).json());
            assertEquals(2, contexts.size());
            assertNotSame(contexts.getFirst().provider(), contexts.getLast().provider());
        }
    }

    @Test
    void allConditionSourcesShareNamesAndRejectInvalidCountsBeforeGeneration() {
        var recipe = RECIPES.shapeless("duplicate", MISC, Items.PAPER).unlockedBy("key", Items.STRING);
        var raw = InventoryChangeTrigger.TriggerInstance.hasItems(Items.DIAMOND);
        var duplicate = assertThrows(IllegalArgumentException.class, () -> recipe.unlockedBy("key", ItemTags.WOOL));
        assertTrue(duplicate.getMessage().contains("example:duplicate"));
        assertThrows(IllegalArgumentException.class, () -> recipe.unlockedBy("key", raw));
        assertThrows(IllegalArgumentException.class, () -> recipe.unlockedBy("key", ctx -> raw));
        assertThrows(IllegalArgumentException.class, () -> recipe.unlockedBy("has_the_recipe", raw));
        assertThrows(IllegalArgumentException.class, () -> recipe.unlockedBy("zero", Items.PAPER, 0));
        assertThrows(IllegalArgumentException.class, () -> recipe.unlockedBy("negative", ItemTags.WOOL, -1));
        assertThrows(IllegalArgumentException.class, () -> recipe.requires(Items.STRING, 0));
        assertThrows(IllegalArgumentException.class, () -> recipe.requires(Ingredient.of(Items.STRING), -1));
    }

    @Test
    void cookingMethodsUseTheirOwnNativeTypesAndCodecDefaults() {
        assertCooking(RECIPES.smelting("smelt", RecipeCategory.FOOD, Items.BAKED_POTATO),
            SmeltingRecipe.class, CookingBookCategory.FOOD, 200);
        assertCooking(RECIPES.blasting("blast", RecipeCategory.BUILDING_BLOCKS, Items.STONE),
            BlastingRecipe.class, CookingBookCategory.BLOCKS, 100);
        assertCooking(RECIPES.smoking("smoke", MISC, Items.BAKED_POTATO),
            SmokingRecipe.class, CookingBookCategory.FOOD, 100);
        assertCooking(RECIPES.campfireCooking("campfire", MISC, Items.BAKED_POTATO),
            CampfireCookingRecipe.class, CookingBookCategory.FOOD, 100);
    }

    private static void assertCooking(CookingRecipeRegistrable declaration, Class<? extends AbstractCookingRecipe> type,
                                      CookingBookCategory category, int ticks) {
        var saved = generate(declaration.requires(Items.POTATO).unlockedBy("potato", Items.POTATO));
        var recipe = assertInstanceOf(type, saved.recipe);
        assertEquals(ticks, recipe.cookingTime());
        assertEquals(0.0F, recipe.experience());
        assertEquals(category, recipe.category());
        assertFalse(saved.json().has("cookingtime"));
    }

    @Test
    void cookingAndStonecuttingResolveSingleInputsAndPreserveOptions() {
        var cooking = RECIPES.smelting("charcoal", MISC, CookingBookCategory.BLOCKS, Items.CHARCOAL)
            .requires(ItemTags.LOGS_THAT_BURN).group("fuel").experience(0.35F).cookingTime(600)
            .unlockedBy("logs", ItemTags.LOGS_THAT_BURN);
        var json = generate(cooking).json();
        assertEquals("blocks", json.get("category").getAsString());
        assertEquals("fuel", json.get("group").getAsString());
        assertEquals("#minecraft:logs_that_burn", json.get("ingredient").getAsString());
        assertEquals(600, json.get("cookingtime").getAsInt());
        assertEquals(0.35F, json.get("experience").getAsFloat());

        var cutting = RECIPES.stonecutting("slabs", MISC, Items.STONE_SLAB, 2)
            .requires(Ingredient.of(Items.STONE)).unlockedBy("stone", Items.STONE);
        var saved = generate(cutting);
        assertInstanceOf(StonecutterRecipe.class, saved.recipe);
        assertEquals("minecraft:stone", saved.json().get("ingredient").getAsString());
        assertEquals(2, saved.result().count());
        assertSame(Items.STONE_SLAB, saved.result().item().value());
    }

    @Test
    void invalidSingleInputDeclarationsFailWithUsefulErrors() {
        var cooking = RECIPES.blasting("bad", MISC, Items.IRON_INGOT).unlockedBy("iron", Items.RAW_IRON);
        var missing = assertThrows(IllegalStateException.class, () -> generate(cooking));
        assertTrue(missing.getMessage().contains("example:bad"));
        assertThrows(IllegalArgumentException.class, () -> cooking.cookingTime(0));
        assertThrows(IllegalArgumentException.class, () -> cooking.experience(-1F));
        assertThrows(IllegalArgumentException.class, () -> cooking.experience(Float.NaN));
        cooking.requires(Items.RAW_IRON);
        assertThrows(IllegalStateException.class, () -> cooking.requires(ItemTags.WOOL));
        var cutting = RECIPES.stonecutting("bad", MISC, Items.STONE_SLAB).requires(Items.STONE);
        assertThrows(IllegalStateException.class, () -> cutting.requires(Ingredient.of(Items.STONE)));
    }

    @Test
    void registeredRecipesAndNativeCallbacksShareOneOutput() {
        var factory = RecipeRegisterFactory.ofNamespace("recipe_owner");
        var store = RegistrationContext.of(factory.namespace()).recipes();
        var pending = new ArrayList<RecipeRegistrable<?>>();
        var custom = factory.shapeless("custom", MISC, Items.PAPER).collectsTo(pending)
            .requires(Items.STRING).unlockedBy("string", Items.STRING);
        assertTrue(store.recipes().isEmpty());
        pending.forEach(RecipeRegistrable::register);
        assertSame(custom, store.recipe(custom.defaultId()).orElseThrow());
        assertThrows(IllegalStateException.class, () -> factory.smoking("custom", MISC, Items.BREAD).register());

        var output = new CapturingOutput();
        var generator = new RecipesGenerator(null, CompletableFuture.completedFuture(registries), store, List.of(
            context -> {
                assertSame(registries, context.registryLookup());
                assertSame(output, context.output());
                assertEquals(List.of(custom.defaultId()), output.ids);
                context.provider().twoByTwoPacker(MISC, Items.CLAY, Items.CLAY_BALL);
            }
        ));
        generator.createRecipeProvider(registries, output).buildRecipes();
        assertEquals(2, output.ids.size());
        assertEquals("minecraft:clay", output.ids.getLast().identifier().toString());
    }

    private static JsonObject item(JsonObject criteria, String name) {
        return criteria.getAsJsonObject(name).getAsJsonObject("conditions").getAsJsonArray("items").get(0).getAsJsonObject();
    }

    private static CapturingOutput generate(RecipeRegistrable<?> declaration) {
        var output = new CapturingOutput();
        var provider = new RecipeGenerationContextImpl(registries, output) {
            @Override
            public void buildRecipes() {
                declaration.save(this);
            }
        };
        provider.buildRecipes();
        assertEquals(List.of(declaration.defaultId()), output.ids);
        return output;
    }

    private static final class CapturingOutput implements RecipeOutput {
        private final List<ResourceKey<Recipe<?>>> ids = new ArrayList<>();
        private Recipe<?> recipe;
        private AdvancementHolder advancement;

        @Override
        public void accept(ResourceKey<Recipe<?>> id, Recipe<?> recipe, AdvancementHolder advancement) {
            ids.add(id);
            this.recipe = recipe;
            this.advancement = advancement;
        }

        JsonObject json() {
            return Recipe.CODEC.encodeStart(registries.createSerializationContext(JsonOps.INSTANCE), recipe)
                .getOrThrow().getAsJsonObject();
        }

        JsonObject criteria() {
            return Advancement.CODEC.encodeStart(registries.createSerializationContext(JsonOps.INSTANCE), advancement.value())
                .getOrThrow().getAsJsonObject().getAsJsonObject("criteria");
        }

        ItemStackTemplate result() {
            return ItemStackTemplate.CODEC.parse(registries.createSerializationContext(JsonOps.INSTANCE), json().get("result"))
                .getOrThrow();
        }

        @Override
        public Advancement.Builder advancement() {
            return Advancement.Builder.recipeAdvancement();
        }

        @Override
        public void includeRootAdvancement() {}
    }
}
