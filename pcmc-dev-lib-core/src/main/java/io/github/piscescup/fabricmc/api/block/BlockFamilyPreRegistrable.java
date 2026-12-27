package io.github.piscescup.fabricmc.api.block;

import io.github.piscescup.fabricmc.api.PreRegistrable;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.UnaryOperator;

/**
 * Selects the variants of an already registered base block. Each selection adds
 * one block and its item, in declaration order. No registry writes occur until
 * {@link #register()}.
 *
 * @param <B> concrete type of the base block
 * @see BlockRegisterFactory#family(Block)
 */
public interface BlockFamilyPreRegistrable<B extends Block>
    extends PreRegistrable<BlockFamilyPostRegistrable<B>>
{
    /** {@return this declaration with a slab using the default paths and copied properties} */
    default BlockFamilyPreRegistrable<B> slab() {
        return slab(options -> {});
    }

    /**
     * Selects and customizes the slab.
     * @param configure overrides applied during batch preparation
     * @return this declaration
     */
    BlockFamilyPreRegistrable<B> slab(Consumer<VariantOptions> configure);

    /** {@return this declaration with stairs based on the base block's default state} */
    default BlockFamilyPreRegistrable<B> stairs() {
        return stairs(options -> {});
    }

    /**
     * Selects and customizes the stairs.
     * @param configure overrides applied during batch preparation
     * @return this declaration
     */
    BlockFamilyPreRegistrable<B> stairs(Consumer<VariantOptions> configure);

    /** {@return this declaration with a wall using the default paths and copied properties} */
    default BlockFamilyPreRegistrable<B> wall() {
        return wall(options -> {});
    }

    /**
     * Selects and customizes the wall.
     * @param configure overrides applied during batch preparation
     * @return this declaration
     */
    BlockFamilyPreRegistrable<B> wall(Consumer<VariantOptions> configure);

    /**
     * Registers all selected variants once. Paths are checked across the entire
     * batch before the first write. Minecraft cannot roll back successful writes
     * if a later constructor fails.
     *
     * @return the registered family, ready for data declarations
     * @throws IllegalStateException if empty, already submitted, or an ID conflicts
     */
    @Override
    BlockFamilyPostRegistrable<B> register();

    /**
     * Overrides for a single member, applied during batch preparation.
     * Property transformations run in the order supplied.
     */
    final class VariantOptions {
        Identifier blockId;
        @Nullable Identifier itemId;
        Function<BlockBehaviour.Properties, BlockBehaviour.Properties> blockProperties = Function.identity();
        Function<Item.Properties, Item.Properties> itemProperties = Function.identity();

        VariantOptions(Identifier blockId) {
            this.blockId = blockId;
        }

        /**
         * Sets the block path. The item follows it by default.
         * @param path path in the family's namespace
         * @return these options
         */
        public VariantOptions path(String path) {
            blockId = blockId.withPath(path);
            return this;
        }

        /**
         * Sets an independent item path.
         * @param path path in the family's namespace
         * @return these options
         */
        public VariantOptions itemPath(String path) {
            itemId = blockId.withPath(path);
            return this;
        }

        /**
         * Adjusts this member's independent copy of the base properties.
         * @param update a transformation returning the properties to use
         * @return these options
         */
        public VariantOptions blockProperties(UnaryOperator<BlockBehaviour.Properties> update) {
            blockProperties = blockProperties.andThen(update);
            return this;
        }

        /**
         * Adjusts this member's block item, starting with a fresh set of properties.
         * @param update a transformation returning the properties to use
         * @return these options
         */
        public VariantOptions blockItemProperties(UnaryOperator<Item.Properties> update) {
            itemProperties = itemProperties.andThen(update);
            return this;
        }
    }
}
