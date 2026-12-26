package io.github.piscescup.fabricmc.api.recipe.cooking;

import io.github.piscescup.fabricmc.api.recipe.RecipeRegistrable;
import io.github.piscescup.fabricmc.api.recipe.RecipeRegisterFactory;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;

/**
 * Configures smelting, blasting, smoking, or campfire cooking.
 * Call exactly one {@code requires} overload. Supplying a second ingredient
 * throws {@link IllegalStateException}. Use a single {@link Ingredient} or
 * an item tag for alternatives.
 *
 * @see RecipeRegisterFactory
 */
public interface CookingRecipeRegistrable extends RecipeRegistrable<CookingRecipeRegistrable> {
    /**
     * Uses the item form of an item or block as the input.
     *
     * @param item the input item or block
     * @return this declaration
     * @throws IllegalStateException if an ingredient has already been supplied
     */
    CookingRecipeRegistrable requires(ItemLike item);

    /**
     * Resolves the input tag when generating the recipe.
     *
     * @param tag the item tag to resolve during generation
     * @return this declaration
     * @throws IllegalStateException if an ingredient has already been supplied
     */
    CookingRecipeRegistrable requires(TagKey<Item> tag);

    /**
     * Uses an existing Minecraft ingredient as the input.
     *
     * @param ingredient the native recipe ingredient
     * @return this declaration
     * @throws IllegalStateException if an ingredient has already been supplied
     */
    CookingRecipeRegistrable requires(Ingredient ingredient);

    /**
     * Sets the non-negative, finite experience reward. Defaults to zero.
     *
     * @param experience experience per completed recipe
     * @return this declaration
     * @throws IllegalArgumentException if the value is negative or non-finite
     */
    CookingRecipeRegistrable experience(float experience);

    /**
     * Sets the positive cooking duration in ticks, overriding the recipe type's default.
     *
     * @param ticks the cooking duration in ticks
     * @return this declaration
     * @throws IllegalArgumentException if the duration is not positive
     */
    CookingRecipeRegistrable cookingTime(int ticks);
}
