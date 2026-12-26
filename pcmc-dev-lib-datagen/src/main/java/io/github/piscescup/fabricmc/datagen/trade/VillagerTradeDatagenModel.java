package io.github.piscescup.fabricmc.datagen.trade;

import io.github.piscescup.fabricmc.datagen.tag.TagGenerationContext;
import io.github.piscescup.fabricmc.store.villager.trade.ReadableVillagerTradesHolder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.trading.TradeSet;
import net.minecraft.world.item.trading.VillagerTrade;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * One snapshot shared by registry bootstraps, dynamic registry providers and trade tags.
 *
 * @author REN YuanTong
 * @since 1.0.0
 */
public final class VillagerTradeDatagenModel {
    private final Map<ResourceKey<VillagerTrade>, VillagerTrade> trades;
    private final Map<ResourceKey<TradeSet>, Function<HolderGetter<VillagerTrade>, TradeSet>> tradeSets;
    private final List<Consumer<TagGenerationContext<VillagerTrade>>> tags;

    private VillagerTradeDatagenModel(VillagerTradeGenerationContext context) {
        trades = Collections.unmodifiableMap(new LinkedHashMap<>(context.trades));
        tradeSets = Collections.unmodifiableMap(new LinkedHashMap<>(context.tradeSets));
        tags = List.copyOf(context.tags);
    }

    public static VillagerTradeDatagenModel create(ReadableVillagerTradesHolder holder) {
        return create(holder, List.of());
    }

    public static VillagerTradeDatagenModel create(
        ReadableVillagerTradesHolder holder,
        List<Consumer<VillagerTradeGenerationContext>> contributors
    ) {
        var context = new VillagerTradeGenerationContext();
        holder.allTrades().values().forEach(levels -> levels.values().forEach(context::addLevel));
        contributors.forEach(contributor -> contributor.accept(context));
        return new VillagerTradeDatagenModel(context);
    }

    public Set<ResourceKey<VillagerTrade>> tradeKeys() {
        return trades.keySet();
    }

    public Set<ResourceKey<TradeSet>> tradeSetKeys() {
        return tradeSets.keySet();
    }

    public void addTags(TagGenerationContext<VillagerTrade> context) {
        tags.forEach(action -> action.accept(context));
    }

    public void bootstrapTrades(BootstrapContext<VillagerTrade> context) {
        trades.forEach(context::register);
    }

    public void bootstrapTradeSets(BootstrapContext<TradeSet> context) {
        HolderGetter<VillagerTrade> lookup = context.lookup(Registries.VILLAGER_TRADE);
        tradeSets.forEach((key, factory) -> context.register(key, factory.apply(lookup)));
    }

    public void registerBootstraps(RegistrySetBuilder builder) {
        builder.add(Registries.VILLAGER_TRADE, this::bootstrapTrades);
        builder.add(Registries.TRADE_SET, this::bootstrapTradeSets);
    }
}
