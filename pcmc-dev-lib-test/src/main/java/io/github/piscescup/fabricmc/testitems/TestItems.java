package io.github.piscescup.fabricmc.testitems;

import io.github.piscescup.fabricmc.api.item.ItemRegisterFactory;
import io.github.piscescup.fabricmc.api.model.ItemModels;
import io.github.piscescup.fabricmc.constants.MCLanguage;
import net.minecraft.world.item.Item;

import static io.github.piscescup.fabricmc.Refs.MOD_ID;
import static io.github.piscescup.fabricmc.Refs.MOD_LOGGER;

/**
 *
 * @author REN YuanTong
 * @since 1.0.0
 */
public class TestItems {
    private static final ItemRegisterFactory ITEMS = ItemRegisterFactory.ofNamespace(MOD_ID);

    public static final Item ITEM1 = ITEMS.path("item1")
        .properties(new Item.Properties())
        .register()
        .translate(MCLanguage.EN_US, "Item 1")
        .translate(MCLanguage.ZH_CN, "测试物品 1")
        .model(ItemModels.generated())
        .get();

    public static final CustomItem CUSTOM_ITEM = ITEMS.path("custom_item", CustomItem::new)
        .properties(new Item.Properties())
        .register()
        .translate(MCLanguage.EN_US, "Custom Item")
        .translate(MCLanguage.ZH_CN, "自定义物品")
        .model(ItemModels.handheld())
        .get();

    public static void registerModItems() {
        MOD_LOGGER.info("Registering Mod Items");
    }

}
