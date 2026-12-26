package io.github.piscescup.fabricmc.store;

import io.github.piscescup.fabricmc.api.loot.BlockLootSpec;
import io.github.piscescup.fabricmc.api.model.BlockModelSpec;
import io.github.piscescup.fabricmc.api.model.ItemModelSpec;
import io.github.piscescup.fabricmc.api.recipe.RecipeRegistrable;
import io.github.piscescup.fabricmc.api.trade.VillagerLevelTradeMetadata;
import io.github.piscescup.fabricmc.constants.MCLanguage;
import io.github.piscescup.fabricmc.store.lang.ReadableTranslationsHolder;
import io.github.piscescup.fabricmc.store.loot.ReadableLootTablesHolder;
import io.github.piscescup.fabricmc.store.model.ReadableModelsHolder;
import io.github.piscescup.fabricmc.store.recipe.ReadableRecipeRegistrablesHolder;
import io.github.piscescup.fabricmc.store.tag.ReadableTagKeysHolder;
import io.github.piscescup.fabricmc.store.villager.trade.ReadableVillagerTradesHolder;
import io.github.piscescup.fabricmc.store.villager.trade.TradeLevel;
import io.github.piscescup.pcommon.lang.validation.NullValidation;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jetbrains.annotations.ApiStatus;

import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * Registration data owned by one mod. Factories and data generation share the
 * same context even when an entry targets another namespace, such as a vanilla tag.
 * Complete registration before starting data generation.
 */
public final class RegistrationContext {
    private static final Map<String, RegistrationContext> CONTEXTS = new ConcurrentHashMap<>();

    private final String modId;
    private final MutableTranslationsHolder translations = new MutableTranslationsHolder();
    private final MutableTagKeysHolder tags = new MutableTagKeysHolder();
    private final MutableModelsHolder models = new MutableModelsHolder();
    private final Map<Block, Function<BlockLootSubProvider, LootTable.Builder>> blockLoot = new LinkedHashMap<>();
    private final MutableRecipeRegistrablesHolder recipes = new MutableRecipeRegistrablesHolder();
    private final MutableVillagerTradeHolder trades = new MutableVillagerTradeHolder();

    private RegistrationContext(String modId) {
        if (modId.isBlank() || !Identifier.isValidNamespace(modId)) {
            throw new IllegalArgumentException("Invalid mod namespace '" + modId + "'");
        }
        this.modId = modId;
    }

    /**
     * Returns the shared data for the given mod namespace.
     */
    public static RegistrationContext of(String modId) {
        return CONTEXTS.computeIfAbsent(NullValidation.requireNonNull(modId, "modId"), RegistrationContext::new);
    }

    public String modId() {
        return modId;
    }

    public ReadableTranslationsHolder translations() {
        return translations;
    }

    public ReadableTagKeysHolder tagKeys() {
        return tags;
    }

    public ReadableModelsHolder models() {
        return models;
    }

    public ReadableLootTablesHolder lootTables() {
        return () -> Collections.unmodifiableMap(blockLoot);
    }

    public ReadableRecipeRegistrablesHolder recipes() {
        return recipes;
    }

    public ReadableVillagerTradesHolder villagerTrades() {
        return trades;
    }

    @ApiStatus.Internal
    public void addTranslation(MCLanguage language, String key, String value) {
        translations.add(language, key, value);
    }

    @ApiStatus.Internal
    public <T> void addTagEntry(TagKey<T> tag, T value) {
        tags.addEntry(tag, value);
    }

    @ApiStatus.Internal
    public <T> void addTagKey(TagKey<T> tag, ResourceKey<T> key) {
        tags.addEntry(tag, key);
    }

    @ApiStatus.Internal
    public <T> void includeTag(TagKey<T> tag, TagKey<T> included) {
        tags.addTag(tag, included);
    }

    @ApiStatus.Internal
    public void addItemModel(Item item, ItemModelSpec spec) {
        models.add(item, spec);
    }

    @ApiStatus.Internal
    public void addBlockModel(Block block, Item item, BlockModelSpec spec) {
        models.add(block, item, spec);
    }

    @ApiStatus.Internal
    public void addBlockLoot(Block block, Item item, BlockLootSpec spec) {
        Objects.requireNonNull(spec, "spec");
        Objects.requireNonNull(item, "item");
        if (block.getLootTable().isEmpty()) {
            throw new IllegalArgumentException(block + " has no loot table");
        }
        if (blockLoot.putIfAbsent(block, provider -> spec.create(provider, block, item)) != null) {
            throw new IllegalStateException("Duplicate loot table for " + block);
        }
    }

    @ApiStatus.Internal
    public void addRecipe(RecipeRegistrable<?> recipe) {
        recipes.add(recipe);
    }

    @ApiStatus.Internal
    public void addTrades(ResourceKey<VillagerProfession> profession,
                          EnumMap<TradeLevel, VillagerLevelTradeMetadata> levels) {
        trades.addAll(profession, levels);
    }
}
