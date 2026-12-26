package io.github.piscescup.fabricmc.datagen.trade;

import io.github.piscescup.fabricmc.api.trade.VillagerLevelTradeBuilder;
import io.github.piscescup.fabricmc.api.trade.VillagerLevelTradeMetadata;
import io.github.piscescup.fabricmc.datagen.tag.TagGenerationContext;
import io.github.piscescup.fabricmc.store.villager.trade.TradeLevel;
import io.github.piscescup.pcommon.lang.validation.NullValidation;
import net.minecraft.core.HolderGetter;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.trading.TradeSet;
import net.minecraft.world.item.trading.VillagerTrade;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Collects extra trade definitions before Fabric bootstraps dynamic registries.
 * Use this context only during the callback. Trade sets can resolve references
 * to trades later through the supplied lookup.
 */
public final class VillagerTradeGenerationContext {
    final Map<ResourceKey<VillagerTrade>, VillagerTrade> trades = new LinkedHashMap<>();
    final Map<ResourceKey<TradeSet>, Function<HolderGetter<VillagerTrade>, TradeSet>> tradeSets = new LinkedHashMap<>();
    final List<Consumer<TagGenerationContext<VillagerTrade>>> tags = new ArrayList<>();

    VillagerTradeGenerationContext() {}

    /** Declares a new dynamic registry entry. */
    public void addTrade(ResourceKey<VillagerTrade> key, VillagerTrade trade) {
        NullValidation.requireNonNull(key, "key");
        NullValidation.requireNonNull(trade, "trade");
        if (trades.putIfAbsent(key, trade) != null) {
            throw new IllegalStateException("Duplicate villager trade key: " + key.identifier());
        }
    }

    /** Declares a trade and includes it in a new or existing trade tag. */
    public void addTrade(TagKey<VillagerTrade> tag, ResourceKey<VillagerTrade> key, VillagerTrade trade) {
        NullValidation.requireNonNull(tag, "tag");
        addTrade(key, trade);
        tags.add(context -> context.tag(tag).add(key));
    }

    /** Declares a trade set whose factory runs during the trade-set bootstrap. */
    public void addTradeSet(ResourceKey<TradeSet> key, Function<HolderGetter<VillagerTrade>, TradeSet> factory) {
        NullValidation.requireNonNull(key, "key");
        NullValidation.requireNonNull(factory, "factory");
        if (tradeSets.putIfAbsent(key, factory) != null) {
            throw new IllegalStateException("Duplicate trade set key: " + key.identifier());
        }
    }

    /**
     * Generates a full level with the same paths and defaults used by professions.
     * The profession must reference the trade-set key to use it in game.
     */
    public void addLevel(Identifier profession, TradeLevel level, Consumer<VillagerLevelTradeBuilder> configure) {
        addLevel(VillagerLevelTradeMetadata.create(profession, level, configure));
    }

    /** Adds a level's trades, tag members and trade set to the same snapshot. */
    public void addLevel(VillagerLevelTradeMetadata metadata) {
        metadata.declaredTrades().forEach(this::addTrade);
        addTradeSet(metadata.tradeSetKey(), lookup -> new TradeSet(
            lookup.getOrThrow(metadata.tradeTag()),
            metadata.amount(),
            metadata.allowDuplicates(),
            metadata.randomSequence()
        ));
        tags.add(context -> {
            var tag = context.tag(metadata.tradeTag());
            metadata.declaredTrades().keySet().forEach(tag::add);
            metadata.includedTrades().forEach(tag::add);
            metadata.includedTags().forEach(tag::addTag);
        });
    }
}
