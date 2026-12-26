package io.github.piscescup.fabricmc.testrecipes;

import io.github.piscescup.fabricmc.api.recipe.RecipeRegisterFactory;
import io.github.piscescup.fabricmc.testblocks.TestBlocks;
import io.github.piscescup.fabricmc.testitems.TestItems;
import net.minecraft.advancements.predicates.MinMaxBounds;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

import static io.github.piscescup.fabricmc.Refs.MOD_ID;

/** Examples of the seven recipe methods sharing one mod namespace. */
public final class TestRecipes {
    private static final RecipeRegisterFactory RECIPES = RecipeRegisterFactory.ofNamespace(MOD_ID);

    private TestRecipes() {}

    /** Collects all example declarations after the items and blocks have been registered. */
    public static void registerRecipes() {
        RECIPES.shaped("test_block1", RecipeCategory.BUILDING_BLOCKS, TestBlocks.TEST_BLOCK1)
            .pattern("IW")
            .pattern("WI")
            .define('I', TestItems.ITEM1)
            .define('W', ItemTags.WOOL)
            .unlockedBy("has_two_wool", ItemTags.WOOL, MinMaxBounds.Ints.atLeast(2))
            .register();

        RECIPES.shapeless("test_item1", RecipeCategory.MISC, TestItems.ITEM1)
            .requires(Items.DIAMOND)
            .requires(ItemTags.WOOL)
            .unlockedBy("test_item1", Items.DIAMOND)
            .register();

        RECIPES.smelting("custom_item_from_smelting", RecipeCategory.MISC, TestItems.CUSTOM_ITEM)
            .requires(TestItems.ITEM1)
            .experience(0.1F)
            .unlockedBy("has_item1", TestItems.ITEM1)
            .register();

        RECIPES.blasting("custom_item_from_blasting", RecipeCategory.MISC, TestItems.CUSTOM_ITEM)
            .requires(Ingredient.of(TestItems.ITEM1))
            .experience(0.1F)
            .unlockedBy("has_item1", TestItems.ITEM1)
            .register();

        RECIPES.smoking("item1_from_smoking", RecipeCategory.FOOD, TestItems.ITEM1)
            .requires(Items.APPLE)
            .experience(0.35F)
            .unlockedBy("has_apple", context -> context.provider().has(Items.APPLE))
            .register();

        RECIPES.campfireCooking("charcoal_from_campfire", RecipeCategory.MISC, Items.CHARCOAL)
            .requires(ItemTags.LOGS_THAT_BURN)
            .cookingTime(600)
            .unlockedBy("has_logs", ItemTags.LOGS_THAT_BURN)
            .register();

        RECIPES.stonecutting("item1_from_stonecutting", RecipeCategory.MISC, TestItems.ITEM1, 2)
            .requires(TestBlocks.TEST_BLOCK1)
            .unlockedBy("has_block", TestBlocks.TEST_BLOCK1)
            .register();
    }
}
