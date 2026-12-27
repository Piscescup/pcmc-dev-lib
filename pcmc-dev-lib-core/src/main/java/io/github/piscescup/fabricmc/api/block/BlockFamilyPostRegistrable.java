package io.github.piscescup.fabricmc.api.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;

import java.util.function.Consumer;

/**
 * Declares data for a registered family. Member callbacks run immediately and
 * throw {@link IllegalStateException} when the requested member was omitted.
 * Use them for translations or for resources left out of the preset.
 *
 * @param <B> concrete type of the base block
 */
public interface BlockFamilyPostRegistrable<B extends Block> {
    /**
     * Configures the registered slab.
     * @param action consumes the slab's registration and its paired item
     * @return this stage
     */
    BlockFamilyPostRegistrable<B> onSlab(Consumer<? super BlockPostRegistrable<SlabBlock>> action);

    /**
     * Configures the registered stairs.
     * @param action consumes the stairs' registration and its paired item
     * @return this stage
     */
    BlockFamilyPostRegistrable<B> onStairs(Consumer<? super BlockPostRegistrable<StairBlock>> action);

    /**
     * Configures the registered wall.
     * @param action consumes the wall's registration and its paired item
     * @return this stage
     */
    BlockFamilyPostRegistrable<B> onWall(Consumer<? super BlockPostRegistrable<WallBlock>> action);

    /**
     * Collects the preset's data for selected members only. This optional step
     * can run once. The mod's enabled data providers write the resources.
     * @param data rules to apply
     * @return this stage
     * @throws IllegalStateException for repeated calls or conflicting declarations
     * @throws IllegalArgumentException if recipes require a missing base item
     */
    BlockFamilyPostRegistrable<B> generate(FamilyData data);

    /** {@return the same immutable snapshot on every call, even without {@link #generate}} */
    BlockFamilyMetadata<B> get();
}
