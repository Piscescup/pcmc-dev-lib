package io.github.piscescup.fabricmc.datagen.loot;

import com.mojang.serialization.JsonOps;
import io.github.piscescup.fabricmc.api.loot.BlockLootSpec;
import io.github.piscescup.fabricmc.api.loot.LootTables;
import io.github.piscescup.fabricmc.store.RegistrationContext;
import net.minecraft.SharedConstants;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;

class LootTablesGeneratorTest {
    private static CompletableFuture<HolderLookup.Provider> lookup;

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        lookup = CompletableFuture.completedFuture(VanillaRegistries.createLookup());
    }

    private String encode(BlockLootSpec spec, Item blockItem) {
        var provider = new LootTablesGenerator(null, lookup, Map::of, List.of());
        var table = spec.create(provider, Blocks.DIAMOND_ORE, blockItem).setParamSet(LootContextParamSets.BLOCK).build();
        return LootTable.DIRECT_CODEC.encodeStart(lookup.join().createSerializationContext(JsonOps.INSTANCE), table)
            .getOrThrow().toString();
    }

    @Test
    void dropFactoriesUseNativeRulesAndRespectTheActualRegisteredItem() {
        assertTrue(encode(LootTables.dropSelf(), Items.BOOK).contains("minecraft:book"));
        assertTrue(encode(LootTables.dropOther(Items.COAL), Items.BOOK).contains("minecraft:coal"));
        String ore = encode(LootTables.ore(Items.DIAMOND), Items.DIAMOND_ORE);
        assertTrue(ore.contains("minecraft:fortune") && ore.contains("minecraft:silk_touch"));
        assertTrue(ore.contains("minecraft:diamond_ore") && ore.contains("\"minecraft:diamond\""));
        String silk = encode(LootTables.silkTouchOnly(), Items.BOOK);
        assertTrue(silk.contains("minecraft:silk_touch") && silk.contains("minecraft:book"));
        assertFalse(encode(LootTables.empty(), Items.BOOK).contains("minecraft:item"));
    }

    @Test
    void oreDropsRequireTheLinkedItemUsedByVanillaSilkTouch() {
        var error = assertThrows(IllegalArgumentException.class,
            () -> encode(LootTables.ore(Items.DIAMOND), Items.BOOK));
        assertTrue(error.getMessage().contains("Silk Touch") && error.getMessage().contains("minecraft:diamond_ore"));
        var provider = new LootTablesGenerator(null, lookup, Map::of, List.of());
        assertThrows(IllegalArgumentException.class,
            () -> LootTables.ore(Items.DIAMOND).create(provider, Blocks.FIRE, Items.AIR));
    }

    @Test
    void callbacksRunAfterBoundDeclarationsAndCannotReplaceTheirTables() {
        var data = RegistrationContext.of("loot_test");
        var calls = new java.util.ArrayList<String>();
        data.addBlockLoot(Blocks.STONE, Items.STONE, LootTables.custom((provider, block) -> {
            calls.add("declaration");
            return provider.createSingleItemTable(block);
        }));
        assertTrue(calls.isEmpty());
        assertThrows(IllegalStateException.class, () -> data.addBlockLoot(Blocks.STONE, Items.STONE, LootTables.empty()));
        assertThrows(UnsupportedOperationException.class, () -> data.lootTables().blockLootTables().clear());
        assertTrue(RegistrationContext.of("other_loot").lootTables().blockLootTables().isEmpty());
        var provider = new LootTablesGenerator(null, lookup, data.lootTables(), List.of(
            context -> {
                calls.add("callback");
                context.dropSelf(Blocks.DIRT);
            },
            context -> context.dropOther(Blocks.STONE, Items.DIAMOND)
        ));
        var failure = assertThrows(IllegalStateException.class, provider::generate);
        assertTrue(failure.getMessage().contains("minecraft:blocks/stone"));
        assertEquals(List.of("declaration", "callback"), calls);
    }
}
