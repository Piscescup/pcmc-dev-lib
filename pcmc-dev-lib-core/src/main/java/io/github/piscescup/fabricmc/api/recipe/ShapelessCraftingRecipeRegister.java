package io.github.piscescup.fabricmc.api.recipe;

import io.github.piscescup.fabricmc.api.recipe.crafting.ShapelessCraftingRecipeRegistrable;
import io.github.piscescup.fabricmc.store.recipe.RecipeGenerationContext;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/** Replays the ingredient declarations in order on a fresh shapeless builder. */
final class ShapelessCraftingRecipeRegister extends RecipeRegister<ShapelessCraftingRecipeRegistrable>
    implements ShapelessCraftingRecipeRegistrable {
    private final ItemStackTemplate result;
    private final List<Consumer<ShapelessRecipeBuilder>> requirements = new ArrayList<>();

    ShapelessCraftingRecipeRegister(ResourceKey<Recipe<?>> id, RecipeCategory category, ItemStackTemplate result) {
        super(id, category);
        this.result = Objects.requireNonNull(result, "result");
    }

    @Override
    protected ShapelessCraftingRecipeRegistrable self() {
        return this;
    }

    @Override
    public ShapelessCraftingRecipeRegistrable requires(TagKey<Item> tag) {
        Objects.requireNonNull(tag, "tag");
        requirements.add(builder -> builder.requires(tag));
        return this;
    }

    @Override
    public ShapelessCraftingRecipeRegistrable requires(Ingredient ingredient, int count) {
        Objects.requireNonNull(ingredient, "ingredient");
        if (count <= 0) {
            throw new IllegalArgumentException("Ingredient count must be positive");
        }
        requirements.add(builder -> builder.requires(ingredient, count));
        return this;
    }

    @Override
    protected ShapelessRecipeBuilder createBuilder(RecipeGenerationContext context) {
        var builder = context.provider().shapeless(category, result);
        requirements.forEach(requirement -> requirement.accept(builder));
        return builder;
    }
}
