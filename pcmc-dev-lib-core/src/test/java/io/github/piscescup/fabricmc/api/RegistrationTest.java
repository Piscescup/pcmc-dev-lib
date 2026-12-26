package io.github.piscescup.fabricmc.api;

import io.github.piscescup.fabricmc.api.tag.TagKeyPostRegistrable;
import io.github.piscescup.fabricmc.api.tag.TagKeyRegisterFactory;
import io.github.piscescup.fabricmc.api.trade.VillagerLevelTradeMetadata;
import io.github.piscescup.fabricmc.api.trade.VillagerProfessionTradesPostRegistrable;
import io.github.piscescup.fabricmc.api.trade.VillagerProfessionTradesRegisterFactory;
import io.github.piscescup.fabricmc.constants.MCLanguage;
import io.github.piscescup.fabricmc.store.RegistrationContext;
import io.github.piscescup.fabricmc.store.villager.trade.TradeLevel;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RegistrationTest {
    private static final ResourceKey<Registry<String>> TEXT =
        ResourceKey.createRegistryKey(Identifier.parse("example:text"));
    private static final ResourceKey<Registry<String>> OTHER =
        ResourceKey.createRegistryKey(Identifier.parse("example:other"));

    @Test
    void singleTypeParameterAlsoSupportsResultsOutsideRegistries() {
        PreRegistrable<String> declaration = () -> "done";
        PreRegistrable<VillagerProfessionTradesPostRegistrable> trades =
            VillagerProfessionTradesRegisterFactory.create().novice(level -> level.amount(1));
        assertEquals("done", declaration.register());
        assertTrue(trades.register().trades().containsKey(TradeLevel.NOVICE));
    }

    @Test
    void repeatedLevelCallbacksShareOneBuilderInDeclarationOrder() {
        var first = ResourceKey.create(Registries.VILLAGER_TRADE, Identifier.parse("example:coal"));
        var second = ResourceKey.create(Registries.VILLAGER_TRADE, Identifier.parse("example:apples"));
        var trades = VillagerProfessionTradesRegisterFactory.create()
            .novice(level -> level.include(first).amount(2).allowDuplicates(true))
            .master(level -> fail("A different level must not run"))
            .level(TradeLevel.NOVICE, level -> level.include(second).amount(1))
            .register();

        var novice = VillagerLevelTradeMetadata.create(
            Identifier.parse("example:trader"), TradeLevel.NOVICE, trades.trades().get(TradeLevel.NOVICE)
        );
        assertEquals(List.of(first, second), List.copyOf(novice.includedTrades()));
        assertEquals(ConstantValue.exactly(1), novice.amount());
        assertTrue(novice.allowDuplicates());
    }

    @Test
    void metadataRetainsTheConcreteValueAndDerivesItsIdentifierFromTheKey() {
        ResourceKey<Registry<CharSequence>> registry = ResourceKey.createRegistryKey(Identifier.parse("example:words"));
        ResourceKey<CharSequence> key = ResourceKey.create(registry, Identifier.parse("example:word"));
        RegistrationMetadata<CharSequence, String> metadata = new RegistrationMetadata<>(key, "word");
        String value = metadata.entry();
        assertEquals("word", value);
        assertSame(key.identifier(), metadata.identifier());
        assertThrows(NullPointerException.class, () -> new RegistrationMetadata<>(null, value));
        assertThrows(NullPointerException.class, () -> new RegistrationMetadata<>(key, null));
    }

    @Test
    void extendingTheSameForeignTagKeepsContributionsWithTheirOwners() {
        TagKey<String> vanilla = TagKey.create(TEXT, Identifier.parse("minecraft:shared"));
        var first = TagKeyRegisterFactory.ofNamespace("first_owner", TEXT);
        var second = TagKeyRegisterFactory.ofNamespace("second_owner", TEXT);
        PreRegistrable<TagKeyPostRegistrable<String>> stage = first.extend(vanilla).addEntry("first");
        List<TagKey<String>> collected = new ArrayList<>();
        TagKeyPostRegistrable<String> post = stage.register().collectsTo(collected);
        second.extend(vanilla).addEntry("second").register();
        assertSame(vanilla, post.get());
        assertSame(TEXT, post.tagResourceKey());
        assertEquals(vanilla.location(), post.identifier());
        assertEquals(List.of(vanilla), collected);
        assertEquals(Set.of("first"), RegistrationContext.of(first.namespace())
            .tagKeys().getTagCollectors(TEXT).getFirst().includeEntries());
        assertEquals(Set.of("second"), RegistrationContext.of(second.namespace())
            .tagKeys().getTagCollectors(TEXT).getFirst().includeEntries());
    }

    @Test
    void invalidRegistriesAreRejectedEvenForTheSameValueType() {
        var factory = TagKeyRegisterFactory.ofNamespace("registry_test", TEXT);
        TagKey<String> foreign = TagKey.create(OTHER, Identifier.parse("example:wrong"));
        assertThrows(IllegalArgumentException.class, () -> factory.extend(foreign));
        assertThrows(IllegalArgumentException.class, () -> factory.path("a").addTag(foreign));
        assertThrows(IllegalArgumentException.class, () -> factory.path("b")
            .addRegistryKey(ResourceKey.create(OTHER, Identifier.parse("example:wrong"))));
        assertTrue(RegistrationContext.of(factory.namespace()).tagKeys().getTagCollectors(TEXT).isEmpty());
    }

    @Test
    void translationsAreIsolatedAndReadableViewsRejectWrites() {
        var left = RegistrationContext.of("translation_left");
        var right = RegistrationContext.of("translation_right");
        assertSame(left, RegistrationContext.of("translation_left"));
        left.addTranslation(MCLanguage.EN_US, "shared.key", "left");
        right.addTranslation(MCLanguage.EN_US, "shared.key", "right");
        var values = left.translations().translations(MCLanguage.EN_US).translations();
        assertEquals("left", values.get("shared.key"));
        assertEquals("right", right.translations().translations(MCLanguage.EN_US).translations().get("shared.key"));
        assertThrows(UnsupportedOperationException.class, () -> values.put("other", "value"));
        assertThrows(IllegalStateException.class, () -> left.addTranslation(MCLanguage.EN_US, "shared.key", "changed"));
        assertThrows(IllegalArgumentException.class, () -> RegistrationContext.of("invalid id"));
    }
}
