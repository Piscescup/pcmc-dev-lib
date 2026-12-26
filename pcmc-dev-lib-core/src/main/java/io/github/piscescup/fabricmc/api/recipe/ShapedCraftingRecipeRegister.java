package io.github.piscescup.fabricmc.api.recipe;

import io.github.piscescup.fabricmc.api.recipe.crafting.ShapedCraftingRecipeRegistrable;
import io.github.piscescup.fabricmc.store.recipe.RecipeGenerationContext;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/** Retains pattern rows and resolves tag definitions against the active recipe provider. */
final class ShapedCraftingRecipeRegister extends RecipeRegister<ShapedCraftingRecipeRegistrable>
    implements ShapedCraftingRecipeRegistrable {
    private final ItemLike result;
    private final int count;
    private final List<String> rows = new ArrayList<>();
    private final Map<Character, Consumer<ShapedRecipeBuilder>> definitions = new LinkedHashMap<>();
    private boolean showNotification = true;

    ShapedCraftingRecipeRegister(ResourceKey<Recipe<?>> id, RecipeCategory category, ItemLike result, int count) {
        super(id, category);
        this.result = Objects.requireNonNull(result, "result");
        this.count = count;
    }

    @Override
    protected ShapedCraftingRecipeRegistrable self() {
        return this;
    }

    @Override
    public ShapedCraftingRecipeRegistrable showNotification(boolean showNotification) {
        this.showNotification = showNotification;
        return this;
    }

    @Override
    public ShapedCraftingRecipeRegistrable define(Character symbol, TagKey<Item> tag) {
        Objects.requireNonNull(tag, "tag");
        return addDefinition(symbol, builder -> builder.define(symbol, tag));
    }

    @Override
    public ShapedCraftingRecipeRegistrable define(Character symbol, Ingredient ingredient) {
        Objects.requireNonNull(ingredient, "ingredient");
        return addDefinition(symbol, builder -> builder.define(symbol, ingredient));
    }

    private ShapedCraftingRecipeRegistrable addDefinition(Character symbol, Consumer<ShapedRecipeBuilder> definition) {
        Objects.requireNonNull(symbol, "symbol");
        if (symbol == ' ') {
            throw new IllegalArgumentException("Symbol ' ' is reserved and cannot be defined");
        }
        if (definitions.putIfAbsent(symbol, definition) != null) {
            throw new IllegalArgumentException("Symbol '" + symbol + "' is already defined");
        }
        return this;
    }

    @Override
    public ShapedCraftingRecipeRegistrable pattern(String row) {
        rows.add(Objects.requireNonNull(row, "row"));
        return this;
    }

    @Override
    protected ShapedRecipeBuilder createBuilder(RecipeGenerationContext context) {
        var builder = context.provider().shaped(category, result, count);
        rows.forEach(builder::pattern);
        definitions.values().forEach(define -> define.accept(builder));
        return builder.showNotification(showNotification);
    }
}
