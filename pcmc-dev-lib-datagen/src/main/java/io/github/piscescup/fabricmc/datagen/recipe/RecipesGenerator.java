package io.github.piscescup.fabricmc.datagen.recipe;

import io.github.piscescup.fabricmc.api.recipe.RecipeRegistrable;
import io.github.piscescup.fabricmc.store.recipe.ReadableRecipeRegistrablesHolder;
import io.github.piscescup.fabricmc.store.recipe.RecipeGenerationContext;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * Saves all recipes through the same output so Fabric checks IDs across callbacks.
 *
 * @author REN YuanTong
 * @since 1.0.0
 */
public class RecipesGenerator extends FabricRecipeProvider {
    private final Collection<RecipeRegistrable<?>> recipes;
    private final List<Consumer<RecipeGenerationContext>> contributors;

    /**
     * Generates the collected recipes.
     *
     * @param output the Fabric data pack output
     * @param registries registry lookup for this generation run
     * @param holder source of the collected recipe declarations
     */
    public RecipesGenerator(
        FabricPackOutput output,
        CompletableFuture<HolderLookup.Provider> registries,
        ReadableRecipeRegistrablesHolder holder
    ) {
        this(output, registries, holder, List.of());
    }

    /**
     * Runs the callbacks in order after saving the collected recipes.
     *
     * @param output the Fabric data pack output
     * @param registries registry lookup for this generation run
     * @param holder source of the collected recipe declarations
     * @param contributors additional recipes using the same provider and output
     */
    public RecipesGenerator(
        FabricPackOutput output,
        CompletableFuture<HolderLookup.Provider> registries,
        ReadableRecipeRegistrablesHolder holder,
        List<Consumer<RecipeGenerationContext>> contributors
    ) {
        super(output, registries);
        this.recipes = holder.recipes();
        this.contributors = List.copyOf(contributors);
    }

    @Override
    protected @NotNull RecipeProvider createRecipeProvider(
        HolderLookup.@NotNull Provider registries, @NotNull RecipeOutput output
    ) {
        return new RecipeGenerationContextImpl(registries, output) {
            @Override
            public void buildRecipes() {
                recipes.forEach(recipe -> recipe.save(this));
                contributors.forEach(contributor -> contributor.accept(this));
            }
        };
    }

    @Override
    public @NotNull String getName() {
        return "PC MC Develop Lib Recipe Generator";
    }
}
