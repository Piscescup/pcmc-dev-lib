package io.github.piscescup.fabricmc.datagen;

import com.google.gson.JsonParser;
import io.github.piscescup.fabricmc.api.loot.LootTables;
import io.github.piscescup.fabricmc.api.model.ItemModels;
import io.github.piscescup.fabricmc.api.recipe.RecipeRegisterFactory;
import io.github.piscescup.fabricmc.api.tag.TagKeyRegisterFactory;
import io.github.piscescup.fabricmc.constants.MCLanguage;
import io.github.piscescup.fabricmc.store.RegistrationContext;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.minecraft.SharedConstants;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import static org.junit.jupiter.api.Assertions.*;

class ProviderValidationTest {
    private static CompletableFuture<HolderLookup.Provider> lookup;

    @TempDir
    Path temp;

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        lookup = CompletableFuture.completedFuture(VanillaRegistries.createLookup());
    }

    // Unit tests run without a Loader installation. Supply just the pack's ID, name and resource roots.
    private ModContainer mod(String id) {
        var loader = getClass().getClassLoader();
        var metadata = Proxy.newProxyInstance(loader, new Class<?>[]{ModMetadata.class}, (_, method, args) -> switch (method.getName()) {
            case "getId", "getName" -> id;
            default -> throw new AssertionError(method);
        });
        return (ModContainer) Proxy.newProxyInstance(loader, new Class<?>[]{ModContainer.class}, (_, method, args) -> switch (method.getName()) {
            case "getMetadata" -> metadata;
            case "getRootPaths" -> List.of(temp.resolve("generated"), temp.resolve("resources"));
            default -> throw new AssertionError(method);
        });
    }

    private void run(String id, DataGeneratorCollectors collectors) {
        var output = new FabricPackOutput(mod(id), temp.resolve("generated"), false);
        var names = new HashSet<String>();
        for (var factory : collectors.providerFactories()) {
            var provider = factory.create(output, lookup);
            assertTrue(names.add(provider.getName()), "Duplicate provider " + provider.getName());
            provider.run(CachedOutput.NO_CACHE).join();
        }
    }

    @Test
    void fullCollectorChainInstallsEachProviderOncePerPack() {
        String id = "all_providers";
        var collectors = DataGeneratorCollectors.of(id)
            .allLanguagesProvider()
            .allTagsProvider()
            .recipesProvider()
            .modelsProvider()
            .lootTablesProvider()
            .validate(ValidationMode.STRICT);
        collectors.recipesProvider().modelsProvider().lootTablesProvider();
        var data = RegistrationContext.of(id);
        data.addTranslation(MCLanguage.EN_US, "test", "Test");
        data.addTagEntry(BlockTags.MINEABLE_WITH_PICKAXE, Blocks.STONE);
        data.addItemModel(Items.BOOK, ItemModels.generated());
        data.addBlockLoot(Blocks.STONE, Items.STONE, LootTables.dropSelf());
        for (String pack : List.of("main", "alternate")) {
            var output = new FabricPackOutput(mod(id), temp.resolve(pack), false);
            var names = new HashSet<String>();
            for (var factory : collectors.providerFactories()) {
                var provider = factory.create(output, lookup);
                assertTrue(names.add(provider.getName()), "Duplicate provider " + provider.getName());
            }
            assertEquals(5, names.size());
        }
        collectors.buildRegistry(new RegistrySetBuilder());
    }

    @Test
    void automaticDiscoveryIsLateScopedAndCombinesWithExplicitProviders() throws IOException {
        String id = "discovery";
        var tag = TagKey.create(Registries.ITEM, Identifier.parse("discovery:gems"));
        var collectors = DataGeneratorCollectors.of(id)
            .allLanguagesProvider().allLanguagesProvider()
            .allTagsProvider().allTagsProvider()
            .langProvider(MCLanguage.EN_US, (registries, lang) -> lang.add("extra", "Extra"))
            .tagProvider(Registries.ITEM, tags -> tags.tag(tag).add(tags.key(Items.EMERALD)))
            .validate(ValidationMode.STRICT);
        var context = RegistrationContext.of(id);
        context.addTranslation(MCLanguage.EN_US, "registered", "Test");
        context.addTranslation(MCLanguage.ZH_CN, "registered", "测试");
        context.addTranslation(MCLanguage.ZH_CN, "extra", "扩展");
        context.translations().translations(MCLanguage.JA_JP);
        RegistrationContext.of("unrelated").addTranslation(MCLanguage.JA_JP, "other", "Other");
        context.addTagEntry(tag, Items.DIAMOND);
        context.addTagEntry(BlockTags.MINEABLE_WITH_PICKAXE, Blocks.STONE);
        RegistrationContext.of("unrelated").addTagEntry(BlockTags.MINEABLE_WITH_PICKAXE, Blocks.SAND);
        collectors.buildRegistry(new RegistrySetBuilder());
        run(id, collectors);
        var lang = temp.resolve("generated/assets/discovery/lang");
        assertTrue(Files.readString(lang.resolve("en_us.json")).contains("Extra"));
        assertTrue(Files.readString(lang.resolve("zh_cn.json")).contains("扩展"));
        assertFalse(Files.exists(lang.resolve("ja_jp.json")));
        String gems = Files.readString(temp.resolve("generated/data/discovery/tags/item/gems.json"));
        assertTrue(gems.contains("minecraft:diamond") && gems.contains("minecraft:emerald"));
        String pickaxe = Files.readString(temp.resolve("generated/data/minecraft/tags/block/mineable/pickaxe.json"));
        assertTrue(pickaxe.contains("minecraft:stone"));
        assertFalse(pickaxe.contains("minecraft:sand"));
    }

    @Test
    void strictSelectionsReportOmittedProvidersAndRemainClosedAfterFailure() {
        String id = "missing_provider";
        var data = RegistrationContext.of(id);
        data.addTranslation(MCLanguage.ZH_CN, "test", "测试");
        data.addItemModel(Items.BOOK, ItemModels.generated());
        data.addBlockLoot(Blocks.STONE, Items.STONE, LootTables.dropSelf());
        RecipeRegisterFactory.ofNamespace(id).shapeless("test", RecipeCategory.MISC, Items.BOOK)
            .requires(Items.PAPER).unlockedBy("has_paper", Items.PAPER).register();
        data.addTagEntry(BlockTags.MINEABLE_WITH_PICKAXE, Blocks.STONE);
        var collectors = DataGeneratorCollectors.of(id).validate(ValidationMode.STRICT);
        var failure = assertThrows(IllegalStateException.class, () -> collectors.buildRegistry(new RegistrySetBuilder()));
        assertTrue(failure.getMessage().contains("zh_cn"));
        assertTrue(failure.getMessage().contains("minecraft:block"));
        assertTrue(failure.getMessage().contains("modelsProvider"));
        assertTrue(failure.getMessage().contains("lootTablesProvider"));
        assertTrue(failure.getMessage().contains("recipesProvider"));
        assertSame(failure, assertThrows(IllegalStateException.class, () -> collectors.buildRegistry(new RegistrySetBuilder())));
        assertThrows(IllegalStateException.class, collectors::allLanguagesProvider);
        assertThrows(IllegalStateException.class, collectors::allTagsProvider);
        assertThrows(IllegalStateException.class, collectors::modelsProvider);
        assertThrows(IllegalStateException.class, collectors::lootTablesProvider);
        assertThrows(IllegalStateException.class, () -> collectors.validate(ValidationMode.NONE));
        assertDoesNotThrow(() -> DataGeneratorCollectors.of(id).buildRegistry(new RegistrySetBuilder()));
    }

    @Test
    void languageValidationSeesCallbackKeysAndWarnStillWrites() throws IOException {
        String id = "incomplete_language";
        var data = RegistrationContext.of(id);
        data.addTranslation(MCLanguage.EN_US, "a", "first");
        data.addTranslation(MCLanguage.ZH_CN, "a", "第一");
        var strict = DataGeneratorCollectors.of(id).allLanguagesProvider()
            .langProvider(MCLanguage.EN_US, (lookup, builder) -> builder.add("callback", "only in English"))
            .validate(ValidationMode.STRICT);
        var failure = assertThrows(CompletionException.class, () -> run(id, strict));
        assertTrue(failure.getCause().getMessage().contains("callback"));
        assertTrue(failure.getCause().getMessage().contains("zh_cn"));
        Path zh = temp.resolve("generated/assets/incomplete_language/lang/zh_cn.json");
        assertFalse(Files.exists(zh));
        data.addTranslation(MCLanguage.EN_US, "b", "second");
        run(id, DataGeneratorCollectors.of(id).allLanguagesProvider().validate(ValidationMode.WARN));
        assertTrue(Files.exists(zh));
    }

    @Test
    void tagCyclesIncludeOptionalAndNativeEdgesAndDoNotWriteInvalidTags() {
        String id = "cycle";
        var tags = TagKeyRegisterFactory.itemsTagOfNamespace(id);
        var a = TagKey.create(Registries.ITEM, Identifier.parse("cycle:a"));
        var b = TagKey.create(Registries.ITEM, Identifier.parse("cycle:b"));
        tags.extend(a).addTag(b).register();
        var collectors = DataGeneratorCollectors.of(id).allTagsProvider()
            .tagProvider(Registries.ITEM, context -> context.tag(b).addTag(a))
            .validate(ValidationMode.STRICT);
        var failure = assertThrows(CompletionException.class, () -> run(id, collectors));
        assertTrue(failure.getCause().getMessage().contains("cycle:a -> cycle:b -> cycle:a"));
        assertFalse(Files.exists(temp.resolve("generated/data/cycle/tags/item/a.json")));
    }

    @Test
    void modelsCheckActualReferencesIncludingMaterialObjectsAndIgnoreStaleFiles() throws IOException {
        var output = new FabricPackOutput(mod("refs"), temp.resolve("generated"), false);
        var files = Map.of(
            "assets/refs/items/gem.json", JsonParser.parseString("""
                {"model":{"type":"minecraft:condition","on_false":{"model":"refs:item/handmade"},
                    "on_true":{"model":"refs:item/gem"}}}
                """).getAsJsonObject(),
            "assets/refs/models/item/gem.json", JsonParser.parseString("""
                {"parent":"minecraft:item/generated","textures":{"layer0":{"sprite":"refs:item/base"},
                    "layer1":"#layer0","layer2":"other:item/overlay"}}
                """).getAsJsonObject()
        );
        String model = "assets/refs/models/item/handmade.json";
        String texture = "assets/refs/textures/item/base.png";
        Path stale = temp.resolve("generated").resolve(model);
        Files.createDirectories(stale.getParent());
        Files.writeString(stale, "{}");
        var problems = new ResourceChecks(output, files, Set.of()).checkModels();
        assertEquals(2, problems.size());
        assertTrue(problems.stream().anyMatch(p -> p.contains(model)));
        assertTrue(problems.stream().anyMatch(p -> p.contains(texture)));
        Path manual = temp.resolve("resources").resolve(model);
        Files.createDirectories(manual.getParent());
        Files.writeString(manual, "{}");
        assertTrue(new ResourceChecks(output, files, Set.of(texture)).checkModels().isEmpty());
    }
}
