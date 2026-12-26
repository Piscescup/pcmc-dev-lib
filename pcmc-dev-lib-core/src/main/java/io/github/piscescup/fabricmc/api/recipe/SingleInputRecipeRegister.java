package io.github.piscescup.fabricmc.api.recipe;

import io.github.piscescup.fabricmc.store.recipe.RecipeGenerationContext;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;
import org.jspecify.annotations.Nullable;

import java.util.Objects;
import java.util.function.Function;

/** Cooking and stonecutting both accept exactly one ingredient, possibly a tag resolved at save time. */
abstract class SingleInputRecipeRegister<SELF extends RecipeRegistrable<SELF>> extends RecipeRegister<SELF> {
    protected final ItemLike result;
    private @Nullable Function<RecipeProvider, Ingredient> ingredient;

    SingleInputRecipeRegister(ResourceKey<Recipe<?>> id, RecipeCategory category, ItemLike result) {
        super(id, category);
        this.result = Objects.requireNonNull(result, "result");
    }

    public final SELF requires(ItemLike item) {
        return requires(Ingredient.of(Objects.requireNonNull(item, "item")));
    }

    public final SELF requires(Ingredient input) {
        Objects.requireNonNull(input, "input");
        return setIngredient(provider -> input);
    }

    public final SELF requires(TagKey<Item> tag) {
        Objects.requireNonNull(tag, "tag");
        return setIngredient(provider -> provider.tag(tag));
    }

    private SELF setIngredient(Function<RecipeProvider, Ingredient> input) {
        if (ingredient != null) {
            throw new IllegalStateException("Recipe " + defaultId().identifier() + " already has an ingredient");
        }
        ingredient = input;
        return self();
    }

    protected final Ingredient ingredient(RecipeGenerationContext context) {
        if (ingredient == null) {
            throw new IllegalStateException("Missing ingredient for recipe " + defaultId().identifier());
        }
        return ingredient.apply(context.provider());
    }
}
