package io.github.piscescup.fabricmc.api.block;

import io.github.piscescup.pcommon.lang.validation.NullValidation;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Util;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;

/** One batch owns the typed member callbacks. Only the snapshot escapes through get(). */
final class BlockFamilyRegister<B extends Block>
    implements BlockFamilyPreRegistrable<B>, BlockFamilyPostRegistrable<B>
{
    private final BlockRegisterFactory factory;
    private final B base;
    private final Identifier familyId;
    private final Member<SlabBlock> slab = new Member<>("slab", SlabBlock::new);
    private final Member<StairBlock> stairs;
    private final Member<WallBlock> wall = new Member<>("wall", WallBlock::new);
    private final List<Member<?>> selected = new ArrayList<>();
    private final List<BlockPostRegistrable<?>> members = new ArrayList<>();
    private boolean submitted;
    private boolean generated;
    private BlockFamilyMetadata<B> metadata;

    BlockFamilyRegister(BlockRegisterFactory factory, @Nullable String stem, B base) {
        this.factory = factory;
        this.base = NullValidation.requireNonNull(base, "base");
        var key = BuiltInRegistries.BLOCK.getResourceKey(base).orElseThrow(
            () -> new IllegalArgumentException("Register the base block before starting a block family.")
        );
        if (stem != null && stem.isEmpty()) {
            throw new IllegalArgumentException("A block family needs a non-empty path stem.");
        }
        familyId = Identifier.fromNamespaceAndPath(factory.namespace(), stem == null ? key.identifier().getPath() : stem);
        stairs = new Member<>("stairs", properties -> new StairBlock(base.defaultBlockState(), properties));
    }

    @Override
    public BlockFamilyPreRegistrable<B> slab(Consumer<VariantOptions> configure) {
        return select(slab, configure);
    }

    @Override
    public BlockFamilyPreRegistrable<B> stairs(Consumer<VariantOptions> configure) {
        return select(stairs, configure);
    }

    @Override
    public BlockFamilyPreRegistrable<B> wall(Consumer<VariantOptions> configure) {
        return select(wall, configure);
    }

    private BlockFamilyPreRegistrable<B> select(Member<?> member, Consumer<VariantOptions> configure) {
        checkOpen();
        if (selected.contains(member)) {
            throw new IllegalStateException("Block family '" + familyId + "' already includes " + member.name);
        }
        member.configure = NullValidation.requireNonNull(configure, "configure");
        selected.add(member);
        return this;
    }

    private void checkOpen() {
        if (submitted) {
            throw new IllegalStateException("Block family '" + familyId + "' was already submitted.");
        }
    }

    @Override
    public BlockFamilyPostRegistrable<B> register() {
        checkOpen();
        if (selected.isEmpty()) {
            throw new IllegalStateException("Select at least one variant for block family '" + familyId + "'.");
        }
        submitted = true;
        // Run every options callback and validate both registries before committing any entry.
        Set<Identifier> blocks = new HashSet<>();
        Set<Identifier> items = new HashSet<>();
        for (Member<?> member : selected) {
            member.prepare(blocks, items);
        }
        for (Member<?> member : selected) {
            members.add(member.register());
        }
        metadata = new BlockFamilyMetadata<>(familyId, base, slab.value(), stairs.value(), wall.value(), members);
        return this;
    }

    private void checkAvailable(Registry<?> registry, Identifier id, Set<Identifier> batch) {
        if (id.getPath().isEmpty()) {
            throw new IllegalArgumentException("Empty variant path in block family '" + familyId + "'.");
        }
        if (!batch.add(id) || registry.containsKey(id)) {
            throw new IllegalStateException("Block family '%s' has a duplicate %s ID '%s'."
                .formatted(familyId, registry.key().identifier().getPath(), id));
        }
    }

    @Override
    public BlockFamilyPostRegistrable<B> onSlab(Consumer<? super BlockPostRegistrable<SlabBlock>> action) {
        return on(slab, action);
    }

    @Override
    public BlockFamilyPostRegistrable<B> onStairs(Consumer<? super BlockPostRegistrable<StairBlock>> action) {
        return on(stairs, action);
    }

    @Override
    public BlockFamilyPostRegistrable<B> onWall(Consumer<? super BlockPostRegistrable<WallBlock>> action) {
        return on(wall, action);
    }

    private <T extends Block> BlockFamilyPostRegistrable<B> on(
        Member<T> member, Consumer<? super BlockPostRegistrable<T>> action
    ) {
        var snapshot = get();
        action.accept(NullValidation.requireNonNullOrThrow(member.post, () -> snapshot.missingVariant(member.name)));
        return this;
    }

    @Override
    public BlockFamilyPostRegistrable<B> generate(FamilyData data) {
        get();
        NullValidation.requireNonNull(data, "data");
        if (generated) {
            throw new IllegalStateException("Already collected data for block family '" + familyId + "'.");
        }
        generated = true;
        data.collect(familyId, base, members);
        return this;
    }

    @Override
    public BlockFamilyMetadata<B> get() {
        return NullValidation.requireNonNullOrThrow(metadata,
            () -> new IllegalStateException("Block family '" + familyId + "' has not been registered."));
    }

    // A full copy can inherit the base's fixed description or loot table. Give the
    // member its own defaults first, so a caller can still override either one.
    static BlockBehaviour.Properties properties(BlockBehaviour base, Identifier blockId) {
        return BlockBehaviour.Properties.ofFullCopy(base)
            .overrideDescription(Util.makeDescriptionId("block", blockId))
            .overrideLootTable(Optional.of(ResourceKey.create(Registries.LOOT_TABLE, blockId.withPrefix("blocks/"))));
    }

    private final class Member<T extends Block> {
        private final String name;
        private final Function<BlockBehaviour.Properties, T> constructor;
        private Consumer<VariantOptions> configure;
        private BlockPreRegistrable<T> pending;
        private BlockPostRegistrable<T> post;

        private Member(String name, Function<BlockBehaviour.Properties, T> constructor) {
            this.name = name;
            this.constructor = constructor;
        }

        private void prepare(Set<Identifier> blocks, Set<Identifier> items) {
            var options = new VariantOptions(familyId.withSuffix("_" + name));
            configure.accept(options);
            var blockId = options.blockId;
            var itemId = options.itemId == null ? blockId : options.itemId;
            checkAvailable(BuiltInRegistries.BLOCK, blockId, blocks);
            checkAvailable(BuiltInRegistries.ITEM, itemId, items);

            var properties = properties(base, blockId);
            if (this == wall) {
                properties.forceSolidOn();
            }
            var blockProperties = options.blockProperties.apply(properties);
            var itemProperties = options.itemProperties.apply(new Item.Properties());
            pending = factory.path(blockId, itemId, constructor)
                .blockProperties(NullValidation.requireNonNull(blockProperties, "blockProperties"))
                .blockItemProperties(NullValidation.requireNonNull(itemProperties, "blockItemProperties"))
                // The default item description uses its own path, which can differ from the block's.
                .blockItemFactory((block, props) -> new BlockItem(block, props.overrideDescription(block.getDescriptionId())));
        }

        private BlockPostRegistrable<T> register() {
            try {
                post = pending.register();
                return post;
            } catch (RuntimeException ex) {
                throw new IllegalStateException("Failed to register " + name + " in block family '" + familyId + "'.", ex);
            }
        }

        private @Nullable T value() {
            return post == null ? null : post.get();
        }
    }
}
