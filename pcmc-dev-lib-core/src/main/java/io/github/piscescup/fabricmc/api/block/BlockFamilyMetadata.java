package io.github.piscescup.fabricmc.api.block;

import io.github.piscescup.pcommon.lang.validation.NullValidation;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Immutable snapshot of a registered block family. Named accessors require that
 * member to have been selected. The two lists contain exactly the selected
 * members in matching declaration order and exclude the base.
 *
 * @param <B> concrete type of the base block
 */
public final class BlockFamilyMetadata<B extends Block> {
    private final Identifier familyId;
    private final B base;
    private final @Nullable SlabBlock slab;
    private final @Nullable StairBlock stairs;
    private final @Nullable WallBlock wall;
    private final List<Block> blocks;
    private final List<Item> items;

    BlockFamilyMetadata(Identifier familyId, B base, @Nullable SlabBlock slab, @Nullable StairBlock stairs,
                        @Nullable WallBlock wall, List<BlockPostRegistrable<?>> members) {
        this.familyId = familyId;
        this.base = base;
        this.slab = slab;
        this.stairs = stairs;
        this.wall = wall;
        blocks = members.stream().<Block>map(BlockPostRegistrable::get).toList();
        items = members.stream().map(BlockPostRegistrable::blockItem).toList();
    }

    /** {@return the original, already registered base} */
    public B base() {
        return base;
    }

    /**
     * {@return the registered slab}
     * @throws IllegalStateException if no slab was selected
     */
    public SlabBlock slab() {
        return requireVariant(slab, "slab");
    }

    /**
     * {@return the registered stairs}
     * @throws IllegalStateException if no stairs were selected
     */
    public StairBlock stairs() {
        return requireVariant(stairs, "stairs");
    }

    /**
     * {@return the registered wall}
     * @throws IllegalStateException if no wall was selected
     */
    public WallBlock wall() {
        return requireVariant(wall, "wall");
    }

    /** {@return an unmodifiable list of variant blocks in declaration order} */
    public List<Block> variantBlocks() {
        return blocks;
    }

    /** {@return the actual paired items in the same order as {@link #variantBlocks()}} */
    public List<Item> variantItems() {
        return items;
    }

    private <T extends Block> T requireVariant(@Nullable T value, String variant) {
        return NullValidation.requireNonNullOrThrow(value, () -> missingVariant(variant));
    }

    IllegalStateException missingVariant(String variant) {
        return new IllegalStateException(
            "Block family '%1$s' has no %2$s. Add .%2$s() before .register().".formatted(familyId, variant)
        );
    }
}
