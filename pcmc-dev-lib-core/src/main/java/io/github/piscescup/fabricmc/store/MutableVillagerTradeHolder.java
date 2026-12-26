package io.github.piscescup.fabricmc.store;

import io.github.piscescup.fabricmc.api.trade.VillagerLevelTradeMetadata;
import io.github.piscescup.fabricmc.store.villager.trade.ReadableVillagerTradesHolder;
import io.github.piscescup.fabricmc.store.villager.trade.TradeLevel;
import io.github.piscescup.pcommon.lang.validation.NullValidation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

final class MutableVillagerTradeHolder
    implements ReadableVillagerTradesHolder
{

    /** Professions in insertion order, each mapped to its career-level metadata. */
    private final Map<ResourceKey<VillagerProfession>, EnumMap<TradeLevel, VillagerLevelTradeMetadata>> professions =
        new LinkedHashMap<>();

    /**
     * Adds one profession-level metadata entry.
     *
     * <p>Equal metadata already stored at this level is accepted without
     * replacing the existing value.</p>
     *
     * @param profession the owning profession key; must not be {@code null}
     * @param metadata the level metadata to add; must not be {@code null}
     * @throws NullPointerException if {@code profession}, {@code metadata}, or its level is {@code null}
     * @throws IllegalStateException if different metadata has already been
     *                               declared for the same profession and level
     */
    public void add(
        @NotNull ResourceKey<VillagerProfession> profession,
        @NotNull VillagerLevelTradeMetadata metadata
    ) {
        NullValidation.requireNonNull(profession, "profession");
        NullValidation.requireNonNull(metadata, "metadata");

        EnumMap<TradeLevel, VillagerLevelTradeMetadata> levels =
            professions.computeIfAbsent(
                profession,
                ignored -> new EnumMap<>(TradeLevel.class)
            );

        VillagerLevelTradeMetadata previous =
            levels.putIfAbsent(
                metadata.level(),
                metadata
            );

        if (previous != null && !previous.equals(metadata)) {
            throw new IllegalStateException(
                "Duplicate villager profession trade metadata: "
                + profession.identifier()
                + ", level="
                + metadata.level()
            );
        }
    }

    /**
     * Adds a snapshot of the supplied levels, checking each level for conflicts.
     *
     * @param profession the owning profession key; must not be {@code null}
     * @param levelTrades the levels to add
     * @throws NullPointerException if either argument is {@code null}
     */
    public void addAll(
        @NotNull ResourceKey<VillagerProfession> profession,
        @NotNull EnumMap<TradeLevel, VillagerLevelTradeMetadata> levelTrades
    ) {
        Objects.requireNonNull(profession, "profession");
        Objects.requireNonNull(levelTrades, "metadata");

        levelTrades.values().forEach(metadata -> add(profession, metadata));
    }

    /** {@inheritDoc} */
    @Override
    public @Nullable VillagerLevelTradeMetadata searchByLevel(
        @NotNull ResourceKey<VillagerProfession> profession,
        @NotNull TradeLevel level
    ) {
        Objects.requireNonNull(profession, "profession");
        Objects.requireNonNull(level, "level");

        Map<TradeLevel, VillagerLevelTradeMetadata> levels =
            professions.get(profession);

        return levels == null
            ? null
            : levels.get(level);
    }

    /** {@inheritDoc} */
    @Override
    public @NotNull Map<TradeLevel, VillagerLevelTradeMetadata> tradesOf(
        @NotNull ResourceKey<VillagerProfession> profession
    ) {
        Objects.requireNonNull(profession, "profession");

        EnumMap<TradeLevel, VillagerLevelTradeMetadata> levels =
            professions.get(profession);

        if (levels == null) {
            return Map.of();
        }

        return Collections.unmodifiableMap(
            new EnumMap<>(levels)
        );
    }

    /** {@inheritDoc} */
    @Override
    public @NotNull Map<ResourceKey<VillagerProfession>, Map<TradeLevel, VillagerLevelTradeMetadata>> allTrades() {
        Map<ResourceKey<VillagerProfession>, Map<TradeLevel, VillagerLevelTradeMetadata>> result = new LinkedHashMap<>();

        professions.forEach(
            (profession, levels) ->
                result.put(
                    profession,
                    Collections.unmodifiableMap(
                        new EnumMap<>(levels)
                    )
                )
        );

        return Collections.unmodifiableMap(result);
    }
}
