package io.github.piscescup.fabricmc.api.recipe;

import io.github.piscescup.fabricmc.api.recipe.cooking.CookingRecipeRegistrable;
import io.github.piscescup.fabricmc.store.recipe.RecipeGenerationContext;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;

import java.util.Objects;

/** Uses the vanilla recipe constructor selected by the factory for all four cooking methods. */
final class CookingRecipeRegister extends SingleInputRecipeRegister<CookingRecipeRegistrable>
    implements CookingRecipeRegistrable {
    private final CookingBookCategory cookingCategory;
    private final AbstractCookingRecipe.Factory<?> factory;
    private int cookingTime;
    private float experience;

    CookingRecipeRegister(ResourceKey<Recipe<?>> id, RecipeCategory category, CookingBookCategory cookingCategory,
                          ItemLike result, int cookingTime, AbstractCookingRecipe.Factory<?> factory) {
        super(id, category, result);
        this.cookingCategory = Objects.requireNonNull(cookingCategory, "cookingCategory");
        this.cookingTime = cookingTime;
        this.factory = factory;
    }

    @Override
    protected CookingRecipeRegistrable self() {
        return this;
    }

    @Override
    public CookingRecipeRegistrable cookingTime(int ticks) {
        if (ticks <= 0) {
            throw new IllegalArgumentException("Cooking time must be positive");
        }
        this.cookingTime = ticks;
        return this;
    }

    @Override
    public CookingRecipeRegistrable experience(float experience) {
        if (!Float.isFinite(experience) || experience < 0) {
            throw new IllegalArgumentException("Cooking experience must be finite and non-negative");
        }
        this.experience = experience;
        return this;
    }

    @Override
    protected SimpleCookingRecipeBuilder createBuilder(RecipeGenerationContext context) {
        return SimpleCookingRecipeBuilder.generic(
            ingredient(context), category, cookingCategory, result, experience, cookingTime, factory
        );
    }
}
