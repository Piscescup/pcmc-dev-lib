package io.github.piscescup.fabricmc.api.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BlockFamilyRegistrationTest {
    private static final BlockRegisterFactory BLOCKS = BlockRegisterFactory.ofNamespace("family_check");

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void emptyFamilyAndRepeatedSelectionsAreRejected() {
        var empty = BLOCKS.family(Blocks.STONE);
        assertThrows(IllegalStateException.class, empty::register);
        assertThrows(IllegalArgumentException.class, () -> BLOCKS.family("", Blocks.STONE));
        var selected = BLOCKS.family("rock", Blocks.STONE).slab();
        var duplicate = assertThrows(IllegalStateException.class, selected::slab);
        assertTrue(duplicate.getMessage().contains("family_check:rock"));
        assertTrue(duplicate.getMessage().contains("slab"));
    }

    @Test
    void conflictingBlockInTheLastMemberFailsBeforeAnyWriteAndClosesTheBatch() {
        var family = BLOCKS.family(Blocks.STONE).slab().stairs()
            .wall(wall -> wall.path("stone_stairs").itemPath("wall_item"));
        var duplicate = assertThrows(IllegalStateException.class, family::register);
        assertTrue(duplicate.getMessage().contains("block ID 'family_check:stone_stairs'"));
        assertFalse(BuiltInRegistries.BLOCK.containsKey(Identifier.parse("family_check:stone_slab")));
        assertFalse(BuiltInRegistries.ITEM.containsKey(Identifier.parse("family_check:stone_slab")));
        assertThrows(IllegalStateException.class, family::register);
        assertThrows(IllegalStateException.class, family::wall);
    }

    @Test
    void itemPathsFollowTheFinalBlockPathUnlessOverridden() {
        var family = BLOCKS.family("bricks", Blocks.STONE_BRICKS)
            .stairs(stairs -> stairs.itemPath("steps").path("other_steps"))
            .slab(slab -> slab.path("steps"));
        var duplicate = assertThrows(IllegalStateException.class, family::register);
        assertTrue(duplicate.getMessage().contains("item ID 'family_check:steps'"));
        assertFalse(BuiltInRegistries.BLOCK.containsKey(Identifier.parse("family_check:other_steps")));
    }

    @Test
    void existingEntriesAreCheckedAgainstTheirOwnRegistry() {
        var vanilla = BlockRegisterFactory.ofNamespace("minecraft");
        var block = vanilla.family(Blocks.STONE).slab();
        assertTrue(assertThrows(IllegalStateException.class, block::register)
            .getMessage().contains("block ID 'minecraft:stone_slab'"));
        var item = vanilla.family("new_stone", Blocks.STONE).wall(wall -> wall.itemPath("paper"));
        assertTrue(assertThrows(IllegalStateException.class, item::register)
            .getMessage().contains("item ID 'minecraft:paper'"));
    }

    @Test
    void optionsAreAppliedOnceInDeclarationOrderBeforeRegistration() {
        var calls = new ArrayList<String>();
        var props = new ArrayList<BlockBehaviour.Properties>();
        var items = new ArrayList<Item.Properties>();
        var failure = new IllegalArgumentException("invalid wall");
        var family = BLOCKS.family(Blocks.STONE)
            .stairs(stairs -> stairs
                .blockProperties(p -> { calls.add("stairs"); props.add(p); return p.strength(2.5F); })
                .blockProperties(p -> { calls.add("sound"); return p; })
                .blockItemProperties(p -> { items.add(p); return p; }))
            .slab(slab -> slab
                .blockProperties(p -> { calls.add("slab"); props.add(p); return p; })
                .blockItemProperties(p -> { items.add(p); return p; }))
            .wall(wall -> { throw failure; });
        assertTrue(calls.isEmpty());
        assertSame(failure, assertThrows(IllegalArgumentException.class, family::register));
        assertEquals(List.of("stairs", "sound", "slab"), calls);
        assertNotSame(props.getFirst(), props.getLast());
        assertNotSame(items.getFirst(), items.getLast());
    }

    @Test
    void fixedNamesAndDropsAreResetBeforeApplyingOverrides() {
        var base = inspect("base", BlockBehaviour.Properties.of().overrideDescription("fixed").noLootTable());
        var id = Identifier.parse("family_check:rocks/test_slab");
        var derived = inspect(id.getPath(), BlockFamilyRegister.properties(base, id));
        assertEquals("block.family_check.rocks.test_slab", derived.getDescriptionId());
        assertEquals(Identifier.parse("family_check:blocks/rocks/test_slab"),
            derived.getLootTable().orElseThrow().identifier());
        var custom = inspect(id.getPath(),
            BlockFamilyRegister.properties(base, id).overrideDescription("custom").noLootTable());
        assertEquals("custom", custom.getDescriptionId());
        assertTrue(custom.getLootTable().isEmpty());
        assertEquals("fixed", base.getDescriptionId());
        assertTrue(base.getLootTable().isEmpty());
    }

    // BlockBehaviour resolves all ID-dependent properties without entering the frozen block registry.
    private static BlockBehaviour inspect(String path, BlockBehaviour.Properties properties) {
        var key = ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("family_check", path));
        return new BlockBehaviour(properties.setId(key)) {
            @Override protected MapCodec<? extends Block> codec() { return Block.CODEC; }
            @Override public Item asItem() { return Items.STONE; }
            @Override protected Block asBlock() { return Blocks.STONE; }
        };
    }
}
