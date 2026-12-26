package io.github.piscescup.fabricmc.api.trade;

import io.github.piscescup.fabricmc.store.villager.trade.TradeLevel;
import io.github.piscescup.fabricmc.utils.resource.IdentifierUtils;
import io.github.piscescup.pcommon.lang.validation.NullValidation;
import io.github.piscescup.pcommon.lang.validation.StateValidation;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.trading.TradeSet;
import net.minecraft.world.item.trading.VillagerTrade;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.NumberProvider;
import org.jetbrains.annotations.NotNull;

import java.util.*;

/**
 * Builds the trade metadata for one profession career level.
 *
 * <p>New trade paths are sorted before resource keys are assigned by
 * {@link #buildBy(Identifier)}. Included trade keys and tags retain their first
 * insertion order. Selection defaults to two trades without duplicates and
 * an empty random-sequence optional.</p>
 *
 * @author REN YuanTong
 * @since 1.0.0
 * @see VillagerLevelTradeBuilder
 * @see VillagerLevelTradeMetadata
 */
final class LevelTradesBuilder
    implements VillagerLevelTradeBuilder
{
    /** Career level used when deriving trade and trade-set identifiers. */
    private final TradeLevel level;

    /** Local trade paths in lexicographic order, resolved during building. */
    private final Map<String, VillagerTrade> tradeMap = new TreeMap<>();

    /** Existing trade references in first-inclusion order. */
    private final Set<ResourceKey<VillagerTrade>> includedTrades =
        new LinkedHashSet<>();

    /** Nested trade tags in first-inclusion order. */
    private final Set<TagKey<VillagerTrade>> includedTags =
        new LinkedHashSet<>();

    /** Selection count, initially the constant 2. */
    private NumberProvider amount = ConstantValue.exactly(2.0F);
    /** Whether selection permits duplicates; initially false. */
    private boolean allowDuplicates;
    /** Explicit random-sequence override, initially empty. */
    private Optional<Identifier> randomSequence = Optional.empty();

    /**
     * Creates an empty level builder with default selection settings.
     *
     * @param level the career level; must not be {@code null}
     * @throws NullPointerException if {@code level} is {@code null}
     */
    LevelTradesBuilder(
        @NotNull TradeLevel level
    ) {
        this.level = NullValidation.requireNonNull(
            level,
            "level"
        );
    }

    /** {@inheritDoc} */
    @Override
    public @NotNull VillagerLevelTradeBuilder add(
        @NotNull String path,
        @NotNull VillagerTrade trade
    ) {
        NullValidation.requireNonNull(path, "path");
        NullValidation.requireNonNull(trade, "trade");

        VillagerTrade previous = this.tradeMap.putIfAbsent(
            path,
            trade
        );

        StateValidation.checkState(previous == null, "The trade for villager %s is repeated", trade);
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public @NotNull VillagerLevelTradeBuilder include(
        @NotNull ResourceKey<VillagerTrade> trade
    ) {
        NullValidation.requireNonNull(trade, "trade");

        includedTrades.add(trade);

        return this;
    }

    /** {@inheritDoc} */
    @Override
    public @NotNull VillagerLevelTradeBuilder includeTag(
        @NotNull TagKey<VillagerTrade> tag
    ) {
        NullValidation.requireNonNull(tag, "tag");

        includedTags.add(tag);
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public @NotNull VillagerLevelTradeBuilder amount(
        @NotNull NumberProvider amount
    ) {
        this.amount = NullValidation.requireNonNull(
            amount,
            "amount"
        );

        return this;
    }

    /** {@inheritDoc} */
    @Override
    public @NotNull VillagerLevelTradeBuilder allowDuplicates(
        boolean allowDuplicates
    ) {
        this.allowDuplicates = allowDuplicates;
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public @NotNull VillagerLevelTradeBuilder randomSequence(
        @NotNull Identifier randomSequence
    ) {
        this.randomSequence = Optional.of(
            NullValidation.requireNonNull(
                randomSequence,
                "randomSequence"
            )
        );

        return this;
    }

    /**
     * Resolves resource identifiers and snapshots this level's declarations.
     *
     * <p>For profession {@code example:trader} and level 1, the tag and trade
     * set both use {@code example:trader/level_1}. A declared trade with local
     * path {@code coal_for_emerald} uses
     * {@code example:trader/1/coal_for_emerald}.</p>
     *
     * <p>Returned maps and sets are unmodifiable copies; trade values and the
     * number provider are shared. The random-sequence optional remains empty
     * unless {@link #randomSequence(Identifier)} supplied an override.</p>
     *
     * @param professionId the identifier of the profession owning this level
     * @return the resolved level metadata
     * @throws NullPointerException if {@code professionId} is {@code null}
     */
    @NotNull
    VillagerLevelTradeMetadata buildBy(Identifier professionId) {

        Identifier levelId = IdentifierUtils.resolveSubPath(
            professionId, "level_" + level.level()
        );

        TagKey<VillagerTrade> tradeTag = TagKey.create(
            Registries.VILLAGER_TRADE,
            levelId
        );

        Map<ResourceKey<VillagerTrade>, VillagerTrade> declaredTrades = new LinkedHashMap<>();
        tradeMap.forEach((path, trade) -> {
            ResourceKey<VillagerTrade> villagerTradeResourceKey = ResourceKey.create(
                Registries.VILLAGER_TRADE,
                IdentifierUtils.resolveSubPath(
                    professionId,
                    Integer.toString(level.level()), path
                )
            );

            declaredTrades.put(villagerTradeResourceKey, trade);
        });

        includedTrades.removeAll(declaredTrades.keySet());

        ResourceKey<TradeSet> tradeSetKey = ResourceKey.create(
            Registries.TRADE_SET,
            levelId
        );

        return new VillagerLevelTradeMetadata(
            level,
            tradeTag,
            tradeSetKey,
            declaredTrades,
            includedTrades,
            includedTags,
            amount,
            allowDuplicates,
            randomSequence
        );
    }
}
