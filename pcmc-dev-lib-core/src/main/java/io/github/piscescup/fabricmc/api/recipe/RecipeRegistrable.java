package io.github.piscescup.fabricmc.api.recipe;

import io.github.piscescup.fabricmc.store.recipe.RecipeGenerationContext;
import net.minecraft.advancements.predicates.ItemPredicate;
import net.minecraft.advancements.predicates.MinMaxBounds;
import net.minecraft.advancements.triggers.Criterion;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.Objects;
import java.util.function.Function;

/**
 * A recipe declaration collected by {@link #register()} and written during data generation.
 * All unlock conditions share one namespace within the recipe. Minecraft treats them as
 * alternatives and reserves {@code has_the_recipe} for its own advancement criterion.
 * Inventory counts apply to a single matching stack.
 *
 * @param <SELF> the fluent type returned when configuring this recipe
 * @author REN YuanTong
 * @since 1.0.0
 * @see RecipeRegisterFactory
 */
public interface RecipeRegistrable<SELF extends RecipeRegistrable<SELF>> {
    /**
     * Resolves an unlock condition against the current registries each time the recipe is saved.
     *
     * @param name unique criterion name within this recipe
     * @param criterion factory invoked during generation in declaration order
     * @return this declaration
     * @throws IllegalArgumentException if the name is reserved or already used by any overload
     */
    SELF unlockedBy(String name, Function<RecipeGenerationContext, ? extends Criterion<?>> criterion);

    /**
     * Adds an already constructed Minecraft criterion.
     *
     * @param name the unique criterion name
     * @param criterion the Minecraft criterion to use
     * @return this declaration
     */
    default SELF unlockedBy(String name, Criterion<?> criterion) {
        Objects.requireNonNull(criterion, "criterion");
        return unlockedBy(name, context -> criterion);
    }

    /**
     * Matches a non-empty stack of this item or block, regardless of stack size.
     *
     * @param name the unique criterion name
     * @param item the item or block to test
     * @return this declaration
     */
    default SELF unlockedBy(String name, ItemLike item) {
        return unlockedBy(name, item, MinMaxBounds.Ints.ANY);
    }

    /**
     * Matches a single stack of exactly the specified positive count.
     *
     * @param name the unique criterion name
     * @param item the item or block to test
     * @param count the exact positive stack size
     * @return this declaration
     * @throws IllegalArgumentException if the count is not positive
     */
    default SELF unlockedBy(String name, ItemLike item, int count) {
        return unlockedBy(name, item, exactCount(count));
    }

    /**
     * Matches an item or block with a stack size in the specified range.
     *
     * @param name the unique criterion name
     * @param item the item or block to test
     * @param count the allowed stack sizes
     * @return this declaration
     */
    default SELF unlockedBy(String name, ItemLike item, MinMaxBounds.Ints count) {
        Objects.requireNonNull(item, "item");
        Objects.requireNonNull(count, "count");
        return unlockedBy(name, context -> context.provider().has(count, item));
    }

    /**
     * Matches a non-empty stack in the given item tag, regardless of stack size.
     *
     * @param name the unique criterion name
     * @param tag the item tag to test
     * @return this declaration
     */
    default SELF unlockedBy(String name, TagKey<Item> tag) {
        return unlockedBy(name, tag, MinMaxBounds.Ints.ANY);
    }

    /**
     * Matches a single stack in the tag with exactly the specified positive count.
     *
     * @param name the unique criterion name
     * @param tag the item tag to test
     * @param count the exact positive stack size
     * @return this declaration
     * @throws IllegalArgumentException if the count is not positive
     */
    default SELF unlockedBy(String name, TagKey<Item> tag, int count) {
        return unlockedBy(name, tag, exactCount(count));
    }

    /**
     * Matches a stack in the tag with a size in the specified range.
     *
     * @param name the unique criterion name
     * @param tag the item tag to test
     * @param count the allowed stack sizes
     * @return this declaration
     */
    default SELF unlockedBy(String name, TagKey<Item> tag, MinMaxBounds.Ints count) {
        Objects.requireNonNull(tag, "tag");
        Objects.requireNonNull(count, "count");
        return unlockedBy(name, context -> RecipeProvider.inventoryTrigger(
            ItemPredicate.Builder.item().of(context.holderGetter(Registries.ITEM), tag).withCount(count)
        ));
    }

    private static MinMaxBounds.Ints exactCount(int count) {
        if (count <= 0) {
            throw new IllegalArgumentException("Unlock count must be positive");
        }
        return MinMaxBounds.Ints.exactly(count);
    }

    /**
     * Sets the recipe-book group where supported. Pass {@code null} to clear it.
     * Minecraft 26.2 ignores groups for stonecutting recipes.
     *
     * @param group recipe-book group
     * @return this declaration
     */
    SELF group(@Nullable String group);

    /**
     * Returns the identifier used by {@link #save(RecipeGenerationContext)}.
     *
     * @return the default recipe resource key
     */
    ResourceKey<Recipe<?>> defaultId();

    /**
     * Registers this definition with the owning mod's recipe store.
     *
     * <p>Registration collects the definition for a later recipe data-provider
     * run. Minecraft loads the generated recipe from the data pack.</p>
     *
     * @throws IllegalStateException if another collected recipe already uses
     *         the same default identifier in the supplied implementation
     */
    void register();

    /**
     * Writes this recipe through the supplied generation context under an
     * explicit resource key.
     *
     * <p>Concrete implementations transfer their retained ingredients,
     * criteria, group, and other recipe-specific options to a Minecraft recipe
     * builder before submitting it to {@link RecipeGenerationContext#output()}.</p>
     *
     * @param context  the active data-generation context
     * @param location the resource key under which the recipe is saved
     */
    void save(RecipeGenerationContext context, ResourceKey<Recipe<?>> location);

    /**
     * Writes this recipe under its {@linkplain #defaultId() default identifier}.
     *
     * @param context the active data-generation context
     * @see #save(RecipeGenerationContext, ResourceKey)
     */
    default void save(final RecipeGenerationContext context) {
        this.save(context, defaultId());
    }

    /**
     * Writes this recipe under an identifier parsed from a string.
     *
     * <p>A namespaced value such as {@code example:compressed_iron} is parsed
     * directly by {@link Identifier#parse(String)} and converted to a recipe
     * resource key. Call {@link #save(RecipeGenerationContext)} when the desired
     * identifier is the recipe's default.</p>
     *
     * @param context the active data-generation context
     * @param id      the namespaced identifier to parse
     * @throws IllegalStateException if the parsed key is the same key instance
     *         as {@link #defaultId()}
     * @see #save(RecipeGenerationContext, ResourceKey)
     */
    default void save(final RecipeGenerationContext context, final String id) {
        ResourceKey<Recipe<?>> defaultKey = this.defaultId();
        ResourceKey<Recipe<?>> overriddenKey = ResourceKey.create(Registries.RECIPE, Identifier.parse(id));
        if (overriddenKey == defaultKey) {
            throw new IllegalStateException("Recipe " + id + " should remove its 'save' argument as it is equal to default one");
        }

        this.save(context, overriddenKey);
    }

    /**
     * Adds this definition to a caller-managed recipe collection.
     *
     * <p>The collection receives this instance immediately. No duplicate check
     * is performed, and the recipe is not added to the owning mod's recipe store.</p>
     *
     * @param recipes the mutable collection that should receive this definition
     * @return this recipe definition
     * @throws UnsupportedOperationException if the collection does not support insertion
     */
    SELF collectsTo(Collection<RecipeRegistrable<?>> recipes);
}
