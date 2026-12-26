package io.github.piscescup.fabricmc.api.recipe;

import io.github.piscescup.fabricmc.api.recipe.stonecutting.StonecuttingRecipeRegistrable;
import io.github.piscescup.fabricmc.store.recipe.RecipeGenerationContext;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.SingleItemRecipeBuilder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;

/** Creates a vanilla stonecutter recipe with an explicit result count. */
final class StonecuttingRecipeRegister extends SingleInputRecipeRegister<StonecuttingRecipeRegistrable>
    implements StonecuttingRecipeRegistrable {
    private final int count;

    StonecuttingRecipeRegister(ResourceKey<Recipe<?>> id, RecipeCategory category, ItemLike result, int count) {
        super(id, category, result);
        this.count = count;
    }

    @Override
    protected StonecuttingRecipeRegistrable self() {
        return this;
    }

    @Override
    protected SingleItemRecipeBuilder createBuilder(RecipeGenerationContext context) {
        return SingleItemRecipeBuilder.stonecutting(ingredient(context), category, result, count);
    }
}
