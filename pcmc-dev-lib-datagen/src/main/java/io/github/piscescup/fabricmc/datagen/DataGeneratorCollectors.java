package io.github.piscescup.fabricmc.datagen;

import io.github.piscescup.fabricmc.constants.MCLanguage;
import io.github.piscescup.fabricmc.datagen.lang.LanguageGenerator;
import io.github.piscescup.fabricmc.datagen.loot.LootTablesGenerator;
import io.github.piscescup.fabricmc.datagen.model.ModelGenerationContext;
import io.github.piscescup.fabricmc.datagen.model.ModelsGenerator;
import io.github.piscescup.fabricmc.datagen.recipe.RecipesGenerator;
import io.github.piscescup.fabricmc.datagen.tag.TagGenerationContext;
import io.github.piscescup.fabricmc.datagen.tag.TagGenerator;
import io.github.piscescup.fabricmc.datagen.trade.TradeSetRegistryGenerator;
import io.github.piscescup.fabricmc.datagen.trade.VillagerTradeDatagenModel;
import io.github.piscescup.fabricmc.datagen.trade.VillagerTradeGenerationContext;
import io.github.piscescup.fabricmc.datagen.trade.VillagerTradeRegistryGenerator;
import io.github.piscescup.fabricmc.store.RegistrationContext;
import io.github.piscescup.fabricmc.store.lang.ReadableTranslationsHolder;
import io.github.piscescup.fabricmc.store.loot.ReadableLootTablesHolder;
import io.github.piscescup.fabricmc.store.model.ReadableModelsHolder;
import io.github.piscescup.fabricmc.store.recipe.ReadableRecipeRegistrablesHolder;
import io.github.piscescup.fabricmc.store.recipe.RecipeGenerationContext;
import io.github.piscescup.fabricmc.store.tag.ReadableTagKeysHolder;
import io.github.piscescup.fabricmc.store.villager.trade.ReadableVillagerTradesHolder;
import io.github.piscescup.pcommon.contract.Builder;
import io.github.piscescup.pcommon.contract.exception.IllegalBuilderConfigurationException;
import io.github.piscescup.pcommon.lang.validation.NullValidation;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator.Pack.RegistryDependentFactory;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider.TranslationBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.DataProvider;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.resources.ResourceKey;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Selects the generators for one mod. Repeating a selection reuses the provider
 * and appends callbacks in declaration order, after the collected registrations.
 *
 * <pre>{@code
 * DataGeneratorCollectors.of(MOD_ID)
 *     .langProvider(MCLanguage.EN_US)
 *     .langProvider(MCLanguage.EN_US, (lookup, lang) -> lang.add("gui.example.title", "Workshop"))
 *     .tagProvider(Registries.ITEM, tags -> tags.tag(MATERIALS).add(tags.key(Items.EMERALD)))
 *     .recipesProvider()
 *     .villagerTradesProvider();
 * }</pre>
 *
 * <p>Configure one instance as an entrypoint field. Call {@link #generate} for
 * the pack and {@link #buildRegistry} for registry bootstraps on that same instance.
 * Fabric can invoke the two entrypoint methods concurrently.</p>
 *
 * @author REN YuanTong
 * @since 1.0.0
 */
public final class DataGeneratorCollectors {
    private final ReadableTranslationsHolder translations;
    private final ReadableTagKeysHolder tags;
    private final ReadableRecipeRegistrablesHolder recipes;
    private final ReadableVillagerTradesHolder trades;
    private final ReadableModelsHolder models;
    private final ReadableLootTablesHolder lootTables;

    private final Map<MCLanguage, List<BiConsumer<HolderLookup.Provider, TranslationBuilder>>> languages =
        new LinkedHashMap<>();
    private final Map<ResourceKey<? extends Registry<?>>, TagPlan<?>> tagPlans = new LinkedHashMap<>();
    private final List<Consumer<RecipeGenerationContext>> recipeContributors = new ArrayList<>();
    private final List<Consumer<VillagerTradeGenerationContext>> tradeContributors = new ArrayList<>();
    private final List<Consumer<ModelGenerationContext>> modelContributors = new ArrayList<>();
    private final List<Consumer<BlockLootSubProvider>> lootContributors = new ArrayList<>();
    private final Set<String> externalResources = new HashSet<>();
    private ValidationMode validation = ValidationMode.NONE;
    private boolean allLanguages;
    private boolean allTags;
    private boolean modelsEnabled;
    private boolean lootEnabled;
    private boolean recipesEnabled;
    private boolean tradesEnabled;
    private volatile boolean started;
    private boolean prepared;
    private RuntimeException preparationFailure;
    private VillagerTradeDatagenModel tradeModel;

    private DataGeneratorCollectors(
        ReadableTranslationsHolder translations, ReadableTagKeysHolder tags,
        ReadableRecipeRegistrablesHolder recipes, ReadableVillagerTradesHolder trades,
        ReadableModelsHolder models, ReadableLootTablesHolder lootTables
    ) {
        this.translations = translations;
        this.tags = tags;
        this.recipes = recipes;
        this.trades = trades;
        this.models = models;
        this.lootTables = lootTables;
    }

    /** Creates a fresh provider selection bound to this mod's registered content. */
    public static DataGeneratorCollectors of(String modId) {
        RegistrationContext context = RegistrationContext.of(modId);
        return new DataGeneratorCollectors(
            context.translations(), context.tagKeys(), context.recipes(), context.villagerTrades(),
            context.models(), context.lootTables()
        );
    }

    /** Optional entry point for callers supplying their own readable data sources. */
    public static DataProviderConfiguration configuration() {
        return new DataProviderConfiguration();
    }

    /** Discover nonempty languages at the start of generation, preserving explicit callbacks. */
    public DataGeneratorCollectors allLanguagesProvider() {
        checkConfigurable();
        allLanguages = true;
        return this;
    }

    /** Discover registries with contributions from this mod, including extensions of vanilla tags. */
    public DataGeneratorCollectors allTagsProvider() {
        checkConfigurable();
        allTags = true;
        return this;
    }

    /** Selects one language file, once per language. */
    public DataGeneratorCollectors langProvider(MCLanguage language) {
        checkConfigurable();
        languages.computeIfAbsent(NullValidation.requireNonNull(language, "language"), _ -> new ArrayList<>());
        return this;
    }

    /** Provides the registry lookup and the same translation builder used for registered names. */
    public DataGeneratorCollectors langProvider(
        MCLanguage language, BiConsumer<HolderLookup.Provider, TranslationBuilder> contributor
    ) {
        NullValidation.requireNonNull(contributor, "contributor");
        langProvider(language);
        languages.get(language).add(contributor);
        return this;
    }

    /** Selects one tag provider for the registry. */
    public <T> DataGeneratorCollectors tagProvider(ResourceKey<? extends Registry<T>> registry) {
        checkConfigurable();
        tagPlan(registry);
        return this;
    }

    /** Appends a typed callback to the selected registry's tag provider. */
    public <T> DataGeneratorCollectors tagProvider(
        ResourceKey<? extends Registry<T>> registry, Consumer<TagGenerationContext<T>> contributor
    ) {
        checkConfigurable();
        NullValidation.requireNonNull(contributor, "contributor");
        tagPlan(registry).contributors.add(contributor);
        return this;
    }

    /** Selects recipe and recipe-advancement generation. */
    public DataGeneratorCollectors recipesProvider() {
        checkConfigurable();
        recipesEnabled = true;
        return this;
    }

    /** Appends recipes using the same registry lookup and recipe output as the built-in definitions. */
    public DataGeneratorCollectors recipesProvider(Consumer<RecipeGenerationContext> contributor) {
        NullValidation.requireNonNull(contributor, "contributor");
        recipesProvider();
        recipeContributors.add(contributor);
        return this;
    }

    /** Selects the client-side model provider for blockstates, models and client item definitions. */
    public DataGeneratorCollectors modelsProvider() {
        checkConfigurable();
        modelsEnabled = true;
        return this;
    }

    /** Adds native block and item callbacks to the shared model provider. */
    public DataGeneratorCollectors modelsProvider(Consumer<ModelGenerationContext> contributor) {
        NullValidation.requireNonNull(contributor, "contributor");
        modelsProvider();
        modelContributors.add(contributor);
        return this;
    }

    /** Selects block loot tables. */
    public DataGeneratorCollectors lootTablesProvider() {
        checkConfigurable();
        lootEnabled = true;
        return this;
    }

    /** Appends a callback using vanilla block loot helpers after the collected declarations. */
    public DataGeneratorCollectors lootTablesProvider(Consumer<BlockLootSubProvider> contributor) {
        NullValidation.requireNonNull(contributor, "contributor");
        lootTablesProvider();
        lootContributors.add(contributor);
        return this;
    }

    /** Enables additional checks on this collector. Defaults to {@link ValidationMode#NONE}. */
    public DataGeneratorCollectors validate(ValidationMode mode) {
        checkConfigurable();
        validation = NullValidation.requireNonNull(mode, "mode");
        return this;
    }

    /** Allow one exact pack-relative resource supplied outside this mod, e.g. by a separate resource pack. */
    public DataGeneratorCollectors externalResource(String path) {
        checkConfigurable();
        externalResources.add(NullValidation.requireNonNull(path, "path"));
        return this;
    }

    /** Enables trade and trade-set bootstraps, their providers, and shared trade tags. */
    public DataGeneratorCollectors villagerTradesProvider() {
        checkConfigurable();
        tradesEnabled = true;
        return this;
    }

    /** Contributes once to the trade snapshot shared by both Fabric entrypoint methods. */
    public DataGeneratorCollectors villagerTradesProvider(Consumer<VillagerTradeGenerationContext> contributor) {
        NullValidation.requireNonNull(contributor, "contributor");
        villagerTradesProvider();
        tradeContributors.add(contributor);
        return this;
    }

    /** Installs the selected providers once in the supplied pack. */
    public void generate(FabricDataGenerator.@NotNull Pack pack) {
        NullValidation.requireNonNull(pack, "pack");
        providerFactories().forEach(pack::addProvider);
    }

    /** Build one plan per pack so validation and native callbacks never cross pack boundaries. */
    List<RegistryDependentFactory<DataProvider>> providerFactories() {
        prepare();
        List<RegistryDependentFactory<DataProvider>> factories = new ArrayList<>();
        var checks = new DataGenerationValidator(validation, externalResources);
        languages.forEach((language, contributors) -> factories.add((output, lookup) -> checks.language(output,
            new LanguageGenerator(output, lookup, language, translations.translations(language), contributors),
            language.getCode()
        )));
        tagPlans.values().forEach(plan -> factories.add(plan.factory(tags, checks)));
        if (modelsEnabled) {
            factories.add((output, lookup) -> checks.models(output,
                ModelsGenerator.create(output, models, modelContributors)));
        }
        if (lootEnabled) {
            factories.add((output, lookup) -> checks.loot(output,
                new LootTablesGenerator(output, lookup, lootTables, lootContributors)));
        }
        if (recipesEnabled) {
            factories.add((output, lookup) -> new RecipesGenerator(output, lookup, recipes, recipeContributors));
        }
        if (tradesEnabled) {
            factories.add((output, lookup) -> new VillagerTradeRegistryGenerator(output, lookup, tradeModel));
            factories.add((output, lookup) -> new TradeSetRegistryGenerator(output, lookup, tradeModel));
        }
        return List.copyOf(factories);
    }

    /** Installs the dynamic registry bootstraps used by the trade providers. */
    public void buildRegistry(@NotNull RegistrySetBuilder builder) {
        NullValidation.requireNonNull(builder, "builder");
        prepare();
        if (tradesEnabled) {
            tradeModel.registerBootstraps(builder);
        }
    }

    // Fabric can start building registries on a worker before the pack is created.
    private synchronized void prepare() {
        if (preparationFailure != null) {
            throw preparationFailure;
        }
        if (started) {
            if (!prepared) throw new IllegalStateException("A callback cannot start generation recursively");
            return;
        }
        started = true;
        try {
            if (allLanguages) {
                translations.languages().forEach(lang -> languages.computeIfAbsent(lang, _ -> new ArrayList<>()));
            }
            if (allTags) tags.registries().forEach(this::selectDiscoveredRegistry);
            if (tradesEnabled) {
                tradeModel = VillagerTradeDatagenModel.create(trades, tradeContributors);
                tagPlan(Registries.VILLAGER_TRADE).contributors.addFirst(tradeModel::addTags);
            }
            if (validation != ValidationMode.NONE) validateSelections();
            prepared = true;
        } catch (RuntimeException failure) {
            // Both entrypoint methods must report the original conflict, whichever runs first.
            preparationFailure = failure;
            throw failure;
        }
    }

    private void validateSelections() {
        List<String> problems = new ArrayList<>();
        if (!allLanguages) {
            translations.languages().stream()
                .filter(language -> !languages.containsKey(language))
                .forEach(language -> problems.add("Missing language provider for " + language.getCode()));
        }
        if (!allTags) {
            tags.registries().stream()
                .filter(registry -> !tagPlans.containsKey(registry))
                .forEach(registry -> problems.add("Missing tag provider for " + registry.identifier()));
        }
        if (!recipesEnabled && !recipes.recipes().isEmpty()) {
            problems.add("Collected recipes require recipesProvider()");
        }
        if (!modelsEnabled && (!models.itemModels().isEmpty() || !models.blockModels().isEmpty())) {
            problems.add("Collected models require modelsProvider()");
        }
        if (!lootEnabled && !lootTables.blockLootTables().isEmpty()) {
            problems.add("Collected block drops require lootTablesProvider()");
        }
        validation.report(problems);
    }

    private void checkConfigurable() {
        if (started) {
            throw new IllegalStateException("Configure providers before generate() or buildRegistry()");
        }
    }

    @SuppressWarnings("unchecked")
    private void selectDiscoveredRegistry(ResourceKey<? extends Registry<?>> registry) {
        // Discovery only selects a provider. Typed callbacks still use the original registry key.
        tagPlan((ResourceKey<? extends Registry<Object>>) registry);
    }

    @SuppressWarnings("unchecked")
    private <T> TagPlan<T> tagPlan(ResourceKey<? extends Registry<T>> registry) {
        NullValidation.requireNonNull(registry, "registry");
        // The only insertion creates a plan with the same T as its registry key.
        return (TagPlan<T>) tagPlans.computeIfAbsent(registry, _ -> new TagPlan<>(registry, new ArrayList<>()));
    }

    private record TagPlan<T>(
        ResourceKey<? extends Registry<T>> registry, List<Consumer<TagGenerationContext<T>>> contributors
    ) {
        RegistryDependentFactory<DataProvider> factory(ReadableTagKeysHolder tags, DataGenerationValidator checks) {
            return (output, lookup) -> checks.tags(output,
                new TagGenerator<>(output, registry, lookup, tags, contributors), registry);
        }
    }

    /** Advanced configuration for custom data sources. Most mods can use {@link #of(String)}. */
    public static final class DataProviderConfiguration implements Builder<DataGeneratorCollectors> {
        private ReadableTranslationsHolder translations;
        private ReadableTagKeysHolder tags;
        private ReadableRecipeRegistrablesHolder recipes;
        private ReadableVillagerTradesHolder trades;
        private ReadableModelsHolder models = ReadableModelsHolder.EMPTY;
        private ReadableLootTablesHolder lootTables = Map::of;

        private DataProviderConfiguration() {}

        public DataProviderConfiguration translationHolder(ReadableTranslationsHolder holder) {
            translations = holder;
            return this;
        }

        public DataProviderConfiguration tagKeyHolder(ReadableTagKeysHolder holder) {
            tags = holder;
            return this;
        }

        public DataProviderConfiguration recipeHolder(ReadableRecipeRegistrablesHolder holder) {
            recipes = holder;
            return this;
        }

        public DataProviderConfiguration villagerTradesHolder(ReadableVillagerTradesHolder holder) {
            trades = holder;
            return this;
        }

        public DataProviderConfiguration modelsHolder(ReadableModelsHolder holder) {
            models = NullValidation.requireNonNull(holder, "holder");
            return this;
        }

        public DataProviderConfiguration lootTablesHolder(ReadableLootTablesHolder holder) {
            lootTables = NullValidation.requireNonNull(holder, "holder");
            return this;
        }

        @Override
        public DataGeneratorCollectors build() {
            if (translations == null) throw IllegalBuilderConfigurationException.missing("translationsHolder");
            if (tags == null) throw IllegalBuilderConfigurationException.missing("tagKeysHolder");
            if (recipes == null) throw IllegalBuilderConfigurationException.missing("recipesHolder");
            if (trades == null) throw IllegalBuilderConfigurationException.missing("villagerTradesHolder");
            return new DataGeneratorCollectors(translations, tags, recipes, trades, models, lootTables);
        }
    }
}
