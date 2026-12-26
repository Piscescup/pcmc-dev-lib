package io.github.piscescup.fabricmc.api.recipe;

import io.github.piscescup.fabricmc.store.RegistrationContext;
import io.github.piscescup.fabricmc.store.recipe.RecipeGenerationContext;
import net.minecraft.advancements.triggers.Criterion;
import net.minecraft.data.recipes.RecipeBuilder;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Recipe;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/** Rebuilds the native builder on each save so registry lookups and recipe outputs stay local to the run. */
abstract class RecipeRegister<SELF extends RecipeRegistrable<SELF>> implements RecipeRegistrable<SELF> {
    private final ResourceKey<Recipe<?>> id;
    protected final RecipeCategory category;
    private final Map<String, Function<RecipeGenerationContext, ? extends Criterion<?>>> criteria = new LinkedHashMap<>();
    private @Nullable String group;

    RecipeRegister(ResourceKey<Recipe<?>> id, RecipeCategory category) {
        this.id = Objects.requireNonNull(id, "id");
        this.category = Objects.requireNonNull(category, "category");
    }

    protected abstract SELF self();

    protected abstract RecipeBuilder createBuilder(RecipeGenerationContext context);

    @Override
    public final ResourceKey<Recipe<?>> defaultId() {
        return id;
    }

    @Override
    public final void register() {
        RegistrationContext.of(id.identifier().getNamespace()).addRecipe(this);
    }

    @Override
    public final SELF collectsTo(Collection<RecipeRegistrable<?>> recipes) {
        recipes.add(this);
        return self();
    }

    @Override
    public final SELF unlockedBy(String name, Function<RecipeGenerationContext, ? extends Criterion<?>> criterion) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(criterion, "criterion");
        if ("has_the_recipe".equals(name)) {
            throw new IllegalArgumentException("Reserved recipe criterion '" + name + "' in " + id.identifier());
        }
        if (criteria.putIfAbsent(name, criterion) != null) {
            throw new IllegalArgumentException("Duplicate recipe criterion '" + name + "' in " + id.identifier());
        }
        return self();
    }

    @Override
    public final SELF group(@Nullable String group) {
        this.group = group;
        return self();
    }

    @Override
    public final void save(RecipeGenerationContext context, ResourceKey<Recipe<?>> location) {
        RecipeBuilder builder = createBuilder(context);
        criteria.forEach((name, factory) -> {
            var criterion = Objects.requireNonNull(factory.apply(context),
                () -> "Null criterion '" + name + "' in " + location.identifier());
            builder.unlockedBy(name, criterion);
        });
        builder.group(group).save(context.output(), location);
    }
}
