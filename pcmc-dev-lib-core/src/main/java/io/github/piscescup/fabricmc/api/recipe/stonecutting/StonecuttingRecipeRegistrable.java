package io.github.piscescup.fabricmc.api.recipe.stonecutting;

import io.github.piscescup.fabricmc.api.recipe.RecipeRegistrable;
import io.github.piscescup.fabricmc.api.recipe.RecipeRegisterFactory;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;

/**
 * Configures a stonecutter recipe. Minecraft 26.2 ignores the recipe-book group.
 * Call exactly one {@code requires} overload. Supplying a second ingredient
 * throws {@link IllegalStateException}. Use a single {@link Ingredient} or
 * an item tag for alternatives.
 *
 * @see RecipeRegisterFactory
 */
public interface StonecuttingRecipeRegistrable extends RecipeRegistrable<StonecuttingRecipeRegistrable> {
    /**
     * Uses the item form of an item or block as the input.
     *
     * @param item the input item or block
     * @return this declaration
     * @throws IllegalStateException if an ingredient has already been supplied
     */
    StonecuttingRecipeRegistrable requires(ItemLike item);

    /**
     * Resolves the input tag when generating the recipe.
     *
     * @param tag the item tag to resolve during generation
     * @return this declaration
     * @throws IllegalStateException if an ingredient has already been supplied
     */
    StonecuttingRecipeRegistrable requires(TagKey<Item> tag);

    /**
     * Uses an existing Minecraft ingredient as the input.
     *
     * @param ingredient the native recipe ingredient
     * @return this declaration
     * @throws IllegalStateException if an ingredient has already been supplied
     */
    StonecuttingRecipeRegistrable requires(Ingredient ingredient);
}
