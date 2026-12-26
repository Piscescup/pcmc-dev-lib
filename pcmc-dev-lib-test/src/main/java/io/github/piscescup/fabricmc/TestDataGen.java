package io.github.piscescup.fabricmc;

import io.github.piscescup.fabricmc.constants.MCLanguage;
import io.github.piscescup.fabricmc.datagen.DataGeneratorCollectors;
import io.github.piscescup.fabricmc.datagen.ValidationMode;
import io.github.piscescup.fabricmc.testblocks.TestBlocks;
import io.github.piscescup.fabricmc.testitems.TestItems;
import io.github.piscescup.fabricmc.testtags.TestItemTagKeys;
import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.VillagerTrade;
import org.jetbrains.annotations.NotNull;

import static io.github.piscescup.fabricmc.Refs.MOD_ID;
import static io.github.piscescup.fabricmc.api.trade.VillagerLevelTradeBuilder.trade;

/** Example of extending collected data without installing a second provider for the same output. */
public class TestDataGen implements DataGeneratorEntrypoint {
    private static final TagKey<VillagerTrade> NOVICE = TagKey.create(
        Registries.VILLAGER_TRADE, Identifier.fromNamespaceAndPath(MOD_ID, "test_trader/level_1")
    );
    private static final ResourceKey<VillagerTrade> PAPER_FOR_EMERALD = ResourceKey.create(
        Registries.VILLAGER_TRADE, Identifier.fromNamespaceAndPath(MOD_ID, "test_trader/1/paper_for_emerald")
    );

    private final DataGeneratorCollectors collectors = DataGeneratorCollectors.of(MOD_ID)
        .allLanguagesProvider()
        .allTagsProvider()
        .recipesProvider()
        .modelsProvider()
        .lootTablesProvider()
        .langProvider(MCLanguage.EN_US, (lookup, lang) -> lang.add("gui." + MOD_ID + ".title", "Trading Post"))
        .langProvider(MCLanguage.EN_US, (lookup, lang) -> lang.add("tooltip." + MOD_ID + ".trade", "Trade with a villager"))
        .langProvider(MCLanguage.ZH_CN, (lookup, lang) -> {
            lang.add("gui." + MOD_ID + ".title", "交易站");
            lang.add("tooltip." + MOD_ID + ".trade", "与村民交易");
        })
        .tagProvider(Registries.ITEM, tags -> tags.tag(TestItemTagKeys.TEST_ITEM_TAG).add(tags.key(Items.EMERALD)))
        .tagProvider(Registries.VILLAGER_TRADE, tags -> tags.tag(NOVICE).add(PAPER_FOR_EMERALD))
        .recipesProvider(context -> context.provider().twoByTwoPacker(
            RecipeCategory.BUILDING_BLOCKS, TestBlocks.CUSTOM_BLOCK, TestItems.CUSTOM_ITEM
        ))
        .villagerTradesProvider(trades ->
            trades.addTrade(PAPER_FOR_EMERALD, trade(Items.PAPER, 16, Items.EMERALD, 1, 12, 2))
        )
        .validate(ValidationMode.STRICT);

    @Override
    public void onInitializeDataGenerator(@NotNull FabricDataGenerator generator) {
        collectors.generate(generator.createPack());
    }

    @Override
    public void buildRegistry(@NotNull RegistrySetBuilder registryBuilder) {
        collectors.buildRegistry(registryBuilder);
    }
}
