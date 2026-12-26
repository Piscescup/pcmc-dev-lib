package io.github.piscescup.fabricmc.api.trade;

import io.github.piscescup.fabricmc.store.villager.trade.TradeLevel;
import io.github.piscescup.pcommon.lang.validation.NullValidation;

import java.util.EnumMap;
import java.util.function.Consumer;

/**
 * Stores the career-level callbacks of a profession trade declaration.
 *
 * <p>Callbacks for the same level run in declaration order on one builder
 * when a profession consumes the declaration. Calling {@link #register()}
 * only exposes the post-registration view.</p>
 *
 * @author REN YuanTong
 * @since 1.0.0
 * @see VillagerProfessionTradesRegisterFactory
 * @see VillagerProfessionTradesPreRegistrable
 */
final class VillagerProfessionTradesRegister
    implements VillagerProfessionTradesPreRegistrable, VillagerProfessionTradesPostRegistrable
{

    /** Retained callbacks in career-level order, also exposed by {@link #trades()}. */
    private final EnumMap<TradeLevel, Consumer<VillagerLevelTradeBuilder>> trades = new EnumMap<>(TradeLevel.class);

    /** {@inheritDoc} */
    @Override
    public VillagerProfessionTradesPreRegistrable level(TradeLevel level, Consumer<VillagerLevelTradeBuilder> action) {
        NullValidation.requireNonNull(action, "action");

        this.trades.merge(level, action, Consumer::andThen);

        return this;
    }

    /** {@inheritDoc} */
    @Override
    public VillagerProfessionTradesPostRegistrable register() {
        return this;
    }

    /** {@inheritDoc} */
    @Override
    public EnumMap<TradeLevel, Consumer<VillagerLevelTradeBuilder>> trades() {
        return trades;
    }
}
