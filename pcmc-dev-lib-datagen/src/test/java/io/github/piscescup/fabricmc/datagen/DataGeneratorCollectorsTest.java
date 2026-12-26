package io.github.piscescup.fabricmc.datagen;

import io.github.piscescup.fabricmc.constants.MCLanguage;
import io.github.piscescup.fabricmc.datagen.lang.LanguageGenerator;
import io.github.piscescup.fabricmc.store.RegistrationContext;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.CachedOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class DataGeneratorCollectorsTest {
    @Test
    void languageCallbacksShareTheBuilderAndRunAfterCollectedNamesInOrder() {
        HolderLookup.Provider lookup = HolderLookup.Provider.create(Stream.empty());
        List<String> keys = new ArrayList<>();
        var language = new LanguageGenerator(null, CompletableFuture.completedFuture(lookup), MCLanguage.EN_US,
            () -> Map.of("registered", "Registered"), List.of(
                (registries, builder) -> {
                    assertSame(lookup, registries);
                    builder.add("gui", "GUI");
                },
                (registries, builder) -> builder.add("tooltip", "Tooltip")
            ));
        language.generateTranslations(lookup, (key, value) -> keys.add(key));
        assertEquals(List.of("registered", "gui", "tooltip"), keys);
    }

    @Test
    void aCallbackCannotSilentlyOverwriteARegisteredTranslation() {
        var lookup = HolderLookup.Provider.create(Stream.empty());
        var language = new LanguageGenerator(null, CompletableFuture.completedFuture(lookup), MCLanguage.EN_US,
            () -> Map.of("item.example.gem", "Gem"), List.of(
                (registries, builder) -> builder.add("item.example.gem", "Duplicate")
            ));
        var error = assertThrows(CompletionException.class, () -> language.run(CachedOutput.NO_CACHE).join());
        assertTrue(error.getCause().getMessage().contains("item.example.gem"));
    }

    @Test
    void repeatedTradeSelectionsContributeOnceEvenWhenPreparedConcurrently() throws Exception {
        var calls = new ArrayList<String>();
        var collectors = DataGeneratorCollectors.of("concurrent_trades")
            .tagProvider(Registries.VILLAGER_TRADE)
            .villagerTradesProvider()
            .villagerTradesProvider(trades -> calls.add("first"))
            .villagerTradesProvider(trades -> calls.add("second"))
            .villagerTradesProvider();
        assertTrue(calls.isEmpty());
        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(() -> collectors.buildRegistry(new RegistrySetBuilder()));
            var second = executor.submit(() -> collectors.buildRegistry(new RegistrySetBuilder()));
            first.get();
            second.get();
        }
        assertEquals(List.of("first", "second"), calls);
        assertThrows(IllegalStateException.class, () -> collectors.langProvider(MCLanguage.EN_US));
        assertThrows(IllegalStateException.class, collectors::recipesProvider);
    }

    @Test
    void duplicateTradeSetKeysAcrossCallbacksReportTheId() {
        var key = ResourceKey.create(Registries.TRADE_SET, Identifier.parse("duplicate:level_1"));
        var collectors = DataGeneratorCollectors.of("duplicate")
            .villagerTradesProvider(trades -> trades.addTradeSet(key, lookup -> fail("Unexpected bootstrap")))
            .villagerTradesProvider(trades -> trades.addTradeSet(key, lookup -> fail("Unexpected bootstrap")));
        var error = assertThrows(IllegalStateException.class, () -> collectors.buildRegistry(new RegistrySetBuilder()));
        assertTrue(error.getMessage().contains("duplicate:level_1"));
        var repeated = assertThrows(IllegalStateException.class, () -> collectors.buildRegistry(new RegistrySetBuilder()));
        assertEquals(error.getMessage(), repeated.getMessage());
    }

    @Test
    void nullContributorsFailAtConfigurationTime() {
        var collectors = DataGeneratorCollectors.of("invalid_contributors");
        assertThrows(NullPointerException.class, () -> collectors.langProvider(MCLanguage.EN_US, null));
        assertThrows(NullPointerException.class, () -> collectors.tagProvider(Registries.ITEM, null));
        assertThrows(NullPointerException.class, () -> collectors.recipesProvider(null));
        assertThrows(NullPointerException.class, () -> collectors.modelsProvider(null));
        assertThrows(NullPointerException.class, () -> collectors.lootTablesProvider(null));
        assertThrows(NullPointerException.class, () -> collectors.validate(null));
        assertThrows(NullPointerException.class, () -> collectors.externalResource(null));
        assertThrows(NullPointerException.class, () -> collectors.villagerTradesProvider(null));
    }

    @Test
    void customSourcesProduceIndependentSelections() {
        var data = RegistrationContext.of("advanced");
        var builder = DataGeneratorCollectors.configuration()
            .translationHolder(data.translations())
            .tagKeyHolder(data.tagKeys())
            .recipeHolder(data.recipes())
            .villagerTradesHolder(data.villagerTrades());
        var first = builder.build();
        first.buildRegistry(new RegistrySetBuilder());
        assertNotSame(first, builder.build().recipesProvider());
    }
}
