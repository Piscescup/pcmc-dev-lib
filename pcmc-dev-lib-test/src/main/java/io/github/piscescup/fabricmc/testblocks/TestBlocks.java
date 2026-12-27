package io.github.piscescup.fabricmc.testblocks;

import io.github.piscescup.fabricmc.api.block.BlockFamilyMetadata;
import io.github.piscescup.fabricmc.api.block.BlockRegisterFactory;
import io.github.piscescup.fabricmc.api.block.FamilyData;
import io.github.piscescup.fabricmc.api.loot.LootTables;
import io.github.piscescup.fabricmc.api.model.BlockModels;
import io.github.piscescup.fabricmc.constants.MCLanguage;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

import static io.github.piscescup.fabricmc.Refs.MOD_ID;
import static io.github.piscescup.fabricmc.Refs.MOD_LOGGER;

/**
 *
 * @author REN YuanTong
 * @since 1.0.0
 */
public class TestBlocks {
    public static final BlockRegisterFactory BLOCKS = BlockRegisterFactory.ofNamespace(MOD_ID);

    public static final Block TEST_BLOCK1 = BLOCKS.path("test_block1")
        .blockProperties(BlockBehaviour.Properties.of()
            .sound(SoundType.ANVIL)
            .strength(1.5F, 1.0F)
            .requiresCorrectToolForDrops()
        )
        .blockItemProperties(new Item.Properties()
            .fireResistant()
        )
        .blockItemFactory(BlockItem::new)
        .register()
        .translate(MCLanguage.EN_US, "Test Block 1")
        .translate(MCLanguage.ZH_CN, "测试方块 1")
        .model(BlockModels.cubeAll())
        .loot(LootTables.dropSelf())
        .get();

    public static final BlockFamilyMetadata<Block> TEST_FAMILY = BLOCKS.family(TEST_BLOCK1)
        .slab()
        .stairs(options -> options.itemPath("test_block1_stairs_item").blockProperties(p -> p.strength(2.5F)))
        .wall()
        .register()
        .onSlab(slab -> slab.translate(MCLanguage.EN_US, "Test Block Slab").translate(MCLanguage.ZH_CN, "测试方块台阶"))
        .onStairs(stairs -> stairs.translate(MCLanguage.EN_US, "Test Block Stairs").translate(MCLanguage.ZH_CN, "测试方块楼梯"))
        .onWall(wall -> wall.translate(MCLanguage.EN_US, "Test Block Wall").translate(MCLanguage.ZH_CN, "测试方块墙"))
        .generate(FamilyData.STONE.with(FamilyData.Rule.SHAPE_TAGS))
        .get();

    public static final CustomBlock CUSTOM_BLOCK = BLOCKS.path("custom_block", CustomBlock::new)
        .blockProperties(BlockBehaviour.Properties.of()
            .sound(SoundType.ANVIL)
            .strength(1.5F, 1.0F)
            .replaceable()
            .requiresCorrectToolForDrops()
        )
        .blockItemProperties(new Item.Properties()
            .fireResistant()
        )
        .blockItemFactory(BlockItem::new)
        .register()
        .translate(MCLanguage.EN_US, "Custom Block")
        .translate(MCLanguage.ZH_CN, "自定义方块")
        .model(BlockModels.cubeBottomTop())
        .loot(LootTables.dropSelf())
        .get();


    public static void registerModBlocks() {
        MOD_LOGGER.info("Registering Mod Blocks");
    }
}
