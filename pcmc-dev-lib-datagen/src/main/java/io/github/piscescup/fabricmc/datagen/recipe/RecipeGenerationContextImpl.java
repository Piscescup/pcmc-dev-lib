package io.github.piscescup.fabricmc.datagen.recipe;

import io.github.piscescup.fabricmc.store.recipe.RecipeGenerationContext;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;

/** The provider itself is the callback context, keeping its registries and output in sync. */
abstract class RecipeGenerationContextImpl extends RecipeProvider implements RecipeGenerationContext {
    RecipeGenerationContextImpl(HolderLookup.Provider registries, RecipeOutput output) {
        super(registries, output);
    }

    @Override
    public final RecipeProvider provider() {
        return this;
    }

    @Override
    public final HolderLookup.Provider registryLookup() {
        return registries;
    }

    @Override
    public final RecipeOutput output() {
        return output;
    }
}
