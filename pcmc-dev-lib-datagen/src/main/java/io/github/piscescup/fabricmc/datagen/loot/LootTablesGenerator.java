package io.github.piscescup.fabricmc.datagen.loot;

import io.github.piscescup.fabricmc.store.loot.ReadableLootTablesHolder;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/** Generates block loot tables and provides the native helpers to additional contributors. */
public final class LootTablesGenerator extends FabricBlockLootSubProvider {
    private final ReadableLootTablesHolder tables;
    private final List<Consumer<BlockLootSubProvider>> contributors;
    private final Set<ResourceKey<LootTable>> written = new HashSet<>();

    public LootTablesGenerator(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries,
                               ReadableLootTablesHolder tables, List<Consumer<BlockLootSubProvider>> contributors) {
        super(output, registries);
        this.tables = tables;
        this.contributors = List.copyOf(contributors);
    }

    @Override
    public void generate() {
        tables.blockLootTables().forEach((block, factory) -> add(block, factory.apply(this)));
        contributors.forEach(contributor -> contributor.accept(this));
    }

    @Override
    public void add(Block block, LootTable.Builder builder) {
        Objects.requireNonNull(builder, () -> "Null loot table for " + block);
        var key = block.getLootTable().orElseThrow(() -> new IllegalArgumentException(block + " has no loot table"));
        // Vanilla stores tables in a map and otherwise silently replaces an earlier builder.
        if (!written.add(key)) {
            throw new IllegalStateException("Duplicate block loot table " + key.identifier());
        }
        super.add(block, builder);
    }
}
