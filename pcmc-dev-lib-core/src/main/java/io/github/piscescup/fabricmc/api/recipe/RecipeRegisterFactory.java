package io.github.piscescup.fabricmc.api.recipe;

import io.github.piscescup.fabricmc.api.RegisterFactory;
import io.github.piscescup.fabricmc.api.recipe.cooking.CookingRecipeRegistrable;
import io.github.piscescup.fabricmc.api.recipe.crafting.ShapedCraftingRecipeRegistrable;
import io.github.piscescup.fabricmc.api.recipe.crafting.ShapelessCraftingRecipeRegistrable;
import io.github.piscescup.fabricmc.api.recipe.stonecutting.StonecuttingRecipeRegistrable;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.crafting.SmokingRecipe;
import net.minecraft.world.level.ItemLike;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

/**
 * Declares crafting, cooking and stonecutting recipes for a single mod.
 * The path determines the recipe ID independently of the result item.
 * Configure ingredients and at least one unlock condition before registration.
 *
 * <pre>{@code
 * var recipes = RecipeRegisterFactory.ofNamespace("example");
 * recipes.smelting("ingot_from_ore", RecipeCategory.MISC, ingot)
 *     .requires(ore)
 *     .experience(0.7F)
 *     .unlockedBy("has_ore", ore)
 *     .register();
 * }</pre>
 *
 * @author REN YuanTong
 * @since 1.0.0
 * @see RecipeRegistrable
 */
public final class RecipeRegisterFactory extends RegisterFactory<Recipe<?>> {
    private RecipeRegisterFactory(String namespace) {
        super(Registries.RECIPE, namespace);
    }

    /**
     * Creates a factory that collects recipes under the supplied mod ID.
     *
     * @param namespace the owning mod ID
     * @return a new recipe factory
     */
    @Contract("_ -> new")
    public static @NotNull RecipeRegisterFactory ofNamespace(String namespace) {
        return new RecipeRegisterFactory(namespace);
    }

    private ResourceKey<Recipe<?>> key(String path) {
        return ResourceKey.create(registryKey(), id(path));
    }

    /**
     * Starts a shaped recipe producing one item or block.
     *
     * @param path the recipe path in this factory's namespace
     * @param category the category for the recipe advancement
     * @param result the output item or block
     * @return a new shaped recipe declaration
     */
    public ShapedCraftingRecipeRegistrable shaped(String path, RecipeCategory category, ItemLike result) {
        return shaped(path, category, result, 1);
    }

    /**
     * Starts a shaped recipe with an explicit output count.
     *
     * @param path the recipe path in this factory's namespace
     * @param category the category for the recipe advancement
     * @param result the output item or block
     * @param count the number of items produced, from 1 to 99
     * @return a new shaped recipe declaration
     * @throws IllegalArgumentException if the output count is outside the supported range
     */
    public ShapedCraftingRecipeRegistrable shaped(String path, RecipeCategory category, ItemLike result, int count) {
        return new ShapedCraftingRecipeRegister(key(path), category, result, resultCount(count));
    }

    /**
     * Starts a shapeless recipe producing one item or block.
     *
     * @param path the recipe path in this factory's namespace
     * @param category the category for the recipe advancement
     * @param result the output item or block
     * @return a new shapeless recipe declaration
     */
    public ShapelessCraftingRecipeRegistrable shapeless(String path, RecipeCategory category, ItemLike result) {
        return shapeless(path, category, result, 1);
    }

    /**
     * Starts a shapeless recipe with an explicit output count.
     *
     * @param path the recipe path in this factory's namespace
     * @param category the category for the recipe advancement
     * @param result the output item or block
     * @param count the number of items produced, from 1 to 99
     * @return a new shapeless recipe declaration
     * @throws IllegalArgumentException if the output count is outside the supported range
     */
    public ShapelessCraftingRecipeRegistrable shapeless(String path, RecipeCategory category, ItemLike result, int count) {
        return shapeless(path, category, new ItemStackTemplate(result.asItem(), resultCount(count)));
    }

    /**
     * Captures the non-empty stack's item, count and component patch at declaration time.
     *
     * @param path the recipe path in this factory's namespace
     * @param category the category for the recipe advancement
     * @param result the non-empty result stack
     * @return a new shapeless recipe declaration
     * @throws IllegalStateException if the stack is empty
     * @throws IllegalArgumentException if the output count is outside the supported range
     */
    public ShapelessCraftingRecipeRegistrable shapeless(String path, RecipeCategory category, ItemStack result) {
        return shapeless(path, category, ItemStackTemplate.fromNonEmptyStack(result));
    }

    /**
     * Copies the stack's component patch and replaces only the count, leaving the source stack unchanged.
     *
     * @param path the recipe path in this factory's namespace
     * @param category the category for the recipe advancement
     * @param result the non-empty result stack
     * @param count the number of items produced, from 1 to 99
     * @return a new shapeless recipe declaration
     * @throws IllegalStateException if the stack is empty
     * @throws IllegalArgumentException if the output count is outside the supported range
     */
    public ShapelessCraftingRecipeRegistrable shapeless(String path, RecipeCategory category, ItemStack result, int count) {
        return shapeless(path, category, ItemStackTemplate.fromNonEmptyStack(result).withCount(resultCount(count)));
    }

    /**
     * Uses a native result template, including its component patch.
     *
     * @param path the recipe path in this factory's namespace
     * @param category the category for the recipe advancement
     * @param result the template including its count and data components
     * @return a new shapeless recipe declaration
     * @throws IllegalArgumentException if the output count is outside the supported range
     */
    public ShapelessCraftingRecipeRegistrable shapeless(String path, RecipeCategory category, ItemStackTemplate result) {
        resultCount(result.count());
        return new ShapelessCraftingRecipeRegister(key(path), category, result);
    }

    /**
     * Starts a furnace recipe with a default duration of 200 ticks.
     * Food and building blocks use their matching cooking categories. Other categories use miscellaneous.
     *
     * @param path the recipe path in this factory's namespace
     * @param category the category for the recipe advancement
     * @param result the output item or block
     * @return a new smelting recipe declaration
     */
    public CookingRecipeRegistrable smelting(String path, RecipeCategory category, ItemLike result) {
        return smelting(path, category, cookingCategory(category), result);
    }

    /**
     * Selects the furnace recipe-book category independently of the advancement category.
     *
     * @param path the recipe path in this factory's namespace
     * @param category the category for the recipe advancement
     * @param cookingCategory the recipe-book category used by the cooking station
     * @param result the output item or block
     * @return a new smelting recipe declaration
     */
    public CookingRecipeRegistrable smelting(
        String path, RecipeCategory category, CookingBookCategory cookingCategory, ItemLike result
    ) {
        return new CookingRecipeRegister(key(path), category, cookingCategory, result, 200, SmeltingRecipe::new);
    }

    /**
     * Starts a blast furnace recipe with a default duration of 100 ticks.
     * Food and building blocks use their matching cooking categories. Other categories use miscellaneous.
     *
     * @param path the recipe path in this factory's namespace
     * @param category the category for the recipe advancement
     * @param result the output item or block
     * @return a new blasting recipe declaration
     */
    public CookingRecipeRegistrable blasting(String path, RecipeCategory category, ItemLike result) {
        return blasting(path, category, cookingCategory(category), result);
    }

    /**
     * Selects the blast furnace recipe-book category independently of the advancement category.
     *
     * @param path the recipe path in this factory's namespace
     * @param category the category for the recipe advancement
     * @param cookingCategory the recipe-book category used by the cooking station
     * @param result the output item or block
     * @return a new blasting recipe declaration
     */
    public CookingRecipeRegistrable blasting(
        String path, RecipeCategory category, CookingBookCategory cookingCategory, ItemLike result
    ) {
        return new CookingRecipeRegister(key(path), category, cookingCategory, result, 100, BlastingRecipe::new);
    }

    /**
     * Starts a smoker recipe in the food category with a default duration of 100 ticks.
     *
     * @param path the recipe path in this factory's namespace
     * @param category the category for the recipe advancement
     * @param result the output item or block
     * @return a new smoking recipe declaration
     */
    public CookingRecipeRegistrable smoking(String path, RecipeCategory category, ItemLike result) {
        return new CookingRecipeRegister(key(path), category, CookingBookCategory.FOOD, result, 100, SmokingRecipe::new);
    }

    /**
     * Uses the Minecraft 26.2 campfire codec default of 100 ticks unless overridden.
     *
     * @param path the recipe path in this factory's namespace
     * @param category the category for the recipe advancement
     * @param result the output item or block
     * @return a new campfire cooking recipe declaration
     */
    public CookingRecipeRegistrable campfireCooking(String path, RecipeCategory category, ItemLike result) {
        return new CookingRecipeRegister(
            key(path), category, CookingBookCategory.FOOD, result, 100, CampfireCookingRecipe::new
        );
    }

    /**
     * Starts a stonecutter recipe producing one item or block.
     *
     * @param path the recipe path in this factory's namespace
     * @param category the category for the recipe advancement
     * @param result the output item or block
     * @return a new stonecutting recipe declaration
     */
    public StonecuttingRecipeRegistrable stonecutting(String path, RecipeCategory category, ItemLike result) {
        return stonecutting(path, category, result, 1);
    }

    /**
     * Starts a stonecutter recipe with an explicit output count.
     *
     * @param path the recipe path in this factory's namespace
     * @param category the category for the recipe advancement
     * @param result the output item or block
     * @param count the number of items produced, from 1 to 99
     * @return a new stonecutting recipe declaration
     * @throws IllegalArgumentException if the output count is outside the supported range
     */
    public StonecuttingRecipeRegistrable stonecutting(String path, RecipeCategory category, ItemLike result, int count) {
        return new StonecuttingRecipeRegister(key(path), category, result, resultCount(count));
    }

    private static CookingBookCategory cookingCategory(RecipeCategory category) {
        return switch (category) {
            case FOOD -> CookingBookCategory.FOOD;
            case BUILDING_BLOCKS -> CookingBookCategory.BLOCKS;
            default -> CookingBookCategory.MISC;
        };
    }

    private static int resultCount(int count) {
        if (count < 1 || count > Item.ABSOLUTE_MAX_STACK_SIZE) {
            throw new IllegalArgumentException("Result count must be between 1 and " + Item.ABSOLUTE_MAX_STACK_SIZE);
        }
        return count;
    }
}
