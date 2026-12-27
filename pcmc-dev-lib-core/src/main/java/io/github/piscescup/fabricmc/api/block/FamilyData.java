package io.github.piscescup.fabricmc.api.block;

import io.github.piscescup.fabricmc.api.loot.LootTables;
import io.github.piscescup.fabricmc.api.model.BlockModels;
import io.github.piscescup.fabricmc.api.recipe.RecipeRegisterFactory;
import io.github.piscescup.fabricmc.api.recipe.RecipeRegistrable;
import io.github.piscescup.fabricmc.api.tag.TagKeyRegisterFactory;
import io.github.piscescup.fabricmc.store.RegistrationContext;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;

/**
 * Immutable data generation rules for the registered variants of a block family.
 * Presets never add variants or redeclare the base block. Both recipe rules
 * require a base block with an item. Shape tags are opt-in on every preset.
 *
 * @see BlockFamilyPostRegistrable#generate(FamilyData)
 */
public final class FamilyData {
    /** Rules are applied in declaration order to each selected variant. */
    public enum Rule {
        /** Blockstates, block models and default inventory models using the base texture. */
        MODELS,
        /** Normal block drops, including two items for a double slab. */
        LOOT,
        /** Shaped crafting recipes using the base item. */
        CRAFTING,
        /** Stonecutter recipes using the base item. */
        STONECUTTING,
        /** Contributes to the vanilla slab, stairs or wall block tag. */
        SHAPE_TAGS
    }

    /** Models and block drops only. */
    public static final FamilyData DECORATION = of(Rule.MODELS, Rule.LOOT);
    /** Models, block drops and crafting recipes. */
    public static final FamilyData WOOD = DECORATION.with(Rule.CRAFTING);
    /** Models, block drops, crafting recipes and stonecutting recipes. */
    public static final FamilyData STONE = WOOD.with(Rule.STONECUTTING);
    /** Models, block drops and stonecutting recipes. */
    public static final FamilyData CUT_ONLY = DECORATION.with(Rule.STONECUTTING);

    private final EnumSet<Rule> rules;

    private FamilyData(EnumSet<Rule> rules) {
        this.rules = rules;
    }

    /**
     * Selects exactly the supplied rules, ignoring duplicates.
     * @param first the first required rule
     * @param rest any other rules to include
     * @return a new immutable preset
     */
    public static FamilyData of(Rule first, Rule... rest) {
        return new FamilyData(EnumSet.of(first, rest));
    }

    /**
     * Adds rules without changing this preset.
     * @param additions rules to include alongside the existing ones
     * @return a new immutable preset
     */
    public FamilyData with(Rule... additions) {
        var copy = rules.clone();
        Collections.addAll(copy, additions);
        return new FamilyData(copy);
    }

    boolean includes(Rule rule) {
        return rules.contains(rule);
    }

    void collect(Identifier familyId, Block base, List<BlockPostRegistrable<?>> members) {
        String namespace = familyId.getNamespace();
        var context = RegistrationContext.of(namespace);
        var baseId = BuiltInRegistries.BLOCK.getKey(base);
        if ((includes(Rule.CRAFTING) || includes(Rule.STONECUTTING)) && base.asItem() == Items.AIR) {
            throw new IllegalArgumentException("Block family '" + familyId + "' cannot generate recipes because base "
                + baseId + " has no item");
        }

        var recipes = RecipeRegisterFactory.ofNamespace(namespace);
        var tags = TagKeyRegisterFactory.blocksTagOfNamespace(namespace);
        var recipeIds = new HashSet<ResourceKey<Recipe<?>>>();
        var lootIds = new HashSet<ResourceKey<LootTable>>();
        if (includes(Rule.LOOT)) {
            // Custom properties may refer to the base's table or another block's table.
            base.getLootTable().ifPresent(lootIds::add);
            for (Block existing : context.lootTables().blockLootTables().keySet()) {
                existing.getLootTable().ifPresent(lootIds::add);
            }
        }

        // Check the whole family before writing any declarations, even for conflicts in the last member.
        var pending = new ArrayList<Runnable>();
        for (var member : members) {
            Block block = member.get();
            Shape shape = Shape.of(block);
            for (Rule rule : rules) {
                switch (rule) {
                    case MODELS -> {
                        if (context.models().blockModels().containsKey(block)) {
                            throw new IllegalStateException("Duplicate block model for " + member.blockId());
                        }
                        pending.add(() -> member.model(BlockModels.familyMember(base)));
                    }
                    case LOOT -> {
                        var id = block.getLootTable().orElseThrow(() ->
                            new IllegalArgumentException(member.blockId() + " has no loot table"));
                        if (!lootIds.add(id)) {
                            throw new IllegalStateException("Duplicate block loot table " + id.identifier());
                        }
                        pending.add(() -> member.loot(shape == Shape.SLAB
                            ? LootTables.custom((provider, slab) -> provider.createSlabItemTable(slab))
                            : LootTables.dropSelf()));
                    }
                    case CRAFTING, STONECUTTING -> {
                        var recipe = shape.recipe(rule, recipes, member, baseId.getPath(), base.asItem());
                        var id = recipe.defaultId();
                        if (!recipeIds.add(id) || context.recipes().recipe(id).isPresent()) {
                            throw new IllegalStateException("Duplicate recipe id: " + id.identifier());
                        }
                        pending.add(recipe::register);
                    }
                    case SHAPE_TAGS -> pending.add(() -> tags.extend(shape.tag).addEntry(block).register());
                }
            }
        }
        pending.forEach(Runnable::run);
    }

    private enum Shape {
        SLAB(BlockTags.SLABS, RecipeCategory.BUILDING_BLOCKS, 6, 2, "###"),
        STAIRS(BlockTags.STAIRS, RecipeCategory.BUILDING_BLOCKS, 4, 1, "#  ", "## ", "###"),
        WALL(BlockTags.WALLS, RecipeCategory.DECORATIONS, 6, 1, "###", "###");

        final TagKey<Block> tag;
        final RecipeCategory category;
        final int crafted;
        final int cut;
        final List<String> pattern;

        Shape(TagKey<Block> tag, RecipeCategory category, int crafted, int cut, String... pattern) {
            this.tag = tag;
            this.category = category;
            this.crafted = crafted;
            this.cut = cut;
            this.pattern = List.of(pattern);
        }

        static Shape of(Block block) {
            return switch (block) {
                case SlabBlock _ -> SLAB;
                case StairBlock _ -> STAIRS;
                case WallBlock _ -> WALL;
                default -> throw new IllegalArgumentException("Unsupported family member " + block);
            };
        }

        RecipeRegistrable<?> recipe(Rule rule, RecipeRegisterFactory recipes, BlockPostRegistrable<?> member,
                                    String basePath, Item input) {
            String path = member.blockId().getPath();
            String criterion = "has_" + BuiltInRegistries.ITEM.getKey(input).getPath();
            if (rule == Rule.STONECUTTING) {
                String cuttingPath = path + "_from_" + basePath + "_stonecutting";
                return recipes.stonecutting(cuttingPath, category, member.blockItem(), cut)
                    .requires(input).unlockedBy(criterion, input);
            }
            var recipe = recipes.shaped(path, category, member.blockItem(), crafted);
            pattern.forEach(recipe::pattern);
            return recipe.define('#', input).unlockedBy(criterion, input);
        }
    }
}
