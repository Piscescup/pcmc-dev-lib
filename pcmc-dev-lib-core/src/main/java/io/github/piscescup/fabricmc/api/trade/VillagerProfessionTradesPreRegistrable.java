package io.github.piscescup.fabricmc.api.trade;

import io.github.piscescup.fabricmc.api.PreRegistrable;
import io.github.piscescup.fabricmc.store.villager.trade.TradeLevel;

import java.util.function.Consumer;

/**
 * Declares trade-building callbacks for a villager profession's career levels.
 *
 * <p>Callbacks are retained until the completed declaration is supplied to
 * {@link io.github.piscescup.fabricmc.api.villager.VillagerProfessionPreRegistrable#tradeSetsByLevel(VillagerProfessionTradesPostRegistrable)
 * VillagerProfessionPreRegistrable.tradeSetsByLevel(...)}. Each configured level
 * then receives a fresh {@link VillagerLevelTradeBuilder}. Unconfigured levels
 * contribute no trade set.</p>
 *
 * <p>Typical usage:</p>
 * <pre>{@code
 * VillagerProfessionTradesPostRegistrable trades =
 *     VillagerProfessionTradesRegisterFactory.create()
 *         .novice(level -> level
 *             .add("coal_for_emerald", VillagerLevelTradeBuilder.trade(
 *                 Items.COAL, 16, Items.EMERALD, 1, 16, 2)))
 *         .novice(level -> level
 *             .add("emerald_for_apples", VillagerLevelTradeBuilder.trade(
 *                 Items.EMERALD, 1, Items.APPLE, 4, 12, 1))
 *             .amount(2))
 *         .register();
 * }</pre>
 *
 * @author REN YuanTong
 * @since 1.0.0
 * @see VillagerProfessionTradesPostRegistrable
 */
public interface VillagerProfessionTradesPreRegistrable
    extends PreRegistrable<VillagerProfessionTradesPostRegistrable>
{
    /**
     * Appends a callback for one career level.
     *
     * <p>When the declaration is attached to a profession, callbacks for the
     * same level run in declaration order on a single builder. Trade paths
     * must be unique within the level. The last explicit value for a setting
     * such as {@link VillagerLevelTradeBuilder#amount(int)} takes effect.</p>
     *
     * @param level the career level to configure; must not be {@code null}
     * @param action the callback that configures that level; must not be {@code null}
     * @return this pre-registration stage
     * @throws NullPointerException if {@code level} or {@code action} is {@code null}
     */
    VillagerProfessionTradesPreRegistrable level(
        TradeLevel level,
        Consumer<VillagerLevelTradeBuilder> action
    );

    /**
     * Appends a callback for {@link TradeLevel#NOVICE} (level 1).
     *
     * @param action the callback for novice trades
     * @return this pre-registration stage
     * @see #level(TradeLevel, Consumer)
     */
    default VillagerProfessionTradesPreRegistrable novice(
        Consumer<VillagerLevelTradeBuilder> action
    ) {
        return level(TradeLevel.NOVICE, action);
    }

    /**
     * Appends a callback for {@link TradeLevel#APPRENTICE} (level 2).
     *
     * @param action the callback for apprentice trades
     * @return this pre-registration stage
     * @see #level(TradeLevel, Consumer)
     */
    default VillagerProfessionTradesPreRegistrable apprentice(
        Consumer<VillagerLevelTradeBuilder> action
    ) {
        return level(TradeLevel.APPRENTICE, action);
    }

    /**
     * Appends a callback for {@link TradeLevel#JOURNEYMAN} (level 3).
     *
     * @param action the callback for journeyman trades
     * @return this pre-registration stage
     * @see #level(TradeLevel, Consumer)
     */
    default VillagerProfessionTradesPreRegistrable journeyman(
        Consumer<VillagerLevelTradeBuilder> action
    ) {
        return level(TradeLevel.JOURNEYMAN, action);
    }

    /**
     * Appends a callback for {@link TradeLevel#EXPERT} (level 4).
     *
     * @param action the callback for expert trades
     * @return this pre-registration stage
     * @see #level(TradeLevel, Consumer)
     */
    default VillagerProfessionTradesPreRegistrable expert(
        Consumer<VillagerLevelTradeBuilder> action
    ) {
        return level(TradeLevel.EXPERT, action);
    }

    /**
     * Appends a callback for {@link TradeLevel#MASTER} (level 5).
     *
     * @param action the callback for master trades
     * @return this pre-registration stage
     * @see #level(TradeLevel, Consumer)
     */
    default VillagerProfessionTradesPreRegistrable master(
        Consumer<VillagerLevelTradeBuilder> action
    ) {
        return level(TradeLevel.MASTER, action);
    }

    /**
     * Exposes the configured callbacks as a completed trade declaration.
     *
     * <p>The supplied implementation returns the same object without invoking
     * callbacks, freezing the configuration, or registering registry entries.
     * Finish configuring this declaration before attaching it to a profession.</p>
     *
     * @return the post-registration view of this declaration
     */
    @Override
    VillagerProfessionTradesPostRegistrable register();
}
