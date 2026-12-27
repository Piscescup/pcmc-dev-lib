# PCMC Develop Lib

**PiscesCup Minecraft Develop Library** (**PCMC Dev Lib**, mod namespace: `pcmc-dev-lib`) is a Java library for
Fabric mods. It provides fluent APIs for registering content and generating
models, blockstates, block loot, translations, tags, recipes and villager trades
for Minecraft 26.2.

> [!WARNING]
> The library is under active development. Public APIs may change before the
> first stable release.

## Requirements

|   Component   |     Version     |
|:-------------:|:---------------:|
|   Minecraft   |      26.2       |
|     Java      |   25 or later   |
| Fabric Loader | 0.19.5 or later |
|  Fabric Loom  |     1.17.20     |

## Supported APIs

- Items and custom item subclasses
- Blocks, custom block subclasses, and their block items
- Block families with slabs, stairs, walls and composable data presets
- Item and block models, client item definitions and blockstates
- Block loot tables
- Creative mode tabs
- Tags for items, blocks, entities, POIs, and other registries
- Shaped and shapeless crafting, smelting, blasting, smoking, campfire cooking and stonecutting
- Points of interest (POIs)
- Villager professions and level-based trades
- Language and tag discovery with optional data generation checks
- Identifier path utilities

## Installation

PCMC Develop Lib does not have a stable public release yet. A public release is
planned for the future.

Once the library is published, you can add it to your project using one of the
following dependency declarations.

### Gradle (Kotlin DSL)

```kotlin
dependencies {
    implementation(
        "io.github.piscescup:pcmc-dev-lib:$pcmc_dev_lib_version"
    )
}
```

### Maven

```xml
<dependency>
    <groupId>io.github.piscescup</groupId>
    <artifactId>pcmc-dev-lib</artifactId>
    <version>${pcmc-dev-lib.version}</version>
</dependency>
```


## Modules and migration

The root dependency exposes `pcmc-dev-lib-core`, `pcmc-dev-lib-datagen` and
`pcmc-dev-lib-utils`. Core contains the registration API and its implementations.
Data generation depends on core. The root Fabric jar bundles all three modules
and the runtime dependencies of `pcommon-util`.

When migrating from the split API and implementation modules, recompile the
consuming mod and update its Fabric dependencies and imports.

- Direct module users can replace the old API and implementation dependencies
  with `pcmc-dev-lib-core`. Add `pcmc-dev-lib-datagen` for data generation.
- Factories live alongside the public registration stages, for example
  `io.github.piscescup.fabricmc.api.item.ItemRegisterFactory` and
  `io.github.piscescup.fabricmc.api.block.BlockRegisterFactory`.
- `RegisterFactory<R>` is now the abstract base class. `PreRegistrable<POST>`
  takes just the result type. Registry entries retain their concrete type
  through `register().translate(...).collectsTo(...).get()`.
- `io.github.piscescup.fabricmc.api.RegistrationMetadata` is a record containing
  the resource key and entry. Its `identifier()` comes from the key.
- Use the factory's `extend(tag)` for existing tags and
  `DataGeneratorCollectors.of(MOD_ID)` for the mod's own data.
- Use `io.github.piscescup.fabricmc.api.recipe.RecipeRegisterFactory` for all
  seven built-in recipe methods. Store mixed declarations as `RecipeRegistrable<?>`.
  Passing no count to `unlockedBy` now accepts any non-empty matching stack.
  Pass `1` explicitly for the previous exact-one item check. Tag counts are honored.

## Quick start

Create one factory per content type and namespace, declare entries as static
fields, and make sure each declaration class is initialized from your mod
initializer.

```java
public final class ExampleMod implements ModInitializer {
    public static final String MOD_ID = "examplemod";

    @Override
    public void onInitialize() {
        ModItems.initialize();
        ModBlocks.initialize();
        ModPoiTypes.initialize();
        ModTags.initialize();
        ModRecipes.initialize();
        ModCreativeTabs.initialize();
        ModVillagerProfessions.initialize();
    }
}
```

An `initialize()` method can be empty. Calling it ensures that the class's
static registration declarations have been evaluated:

```java
public static void initialize() {
}
```

When one content type references another, initialize the referenced type first.
For example, initialize items before tabs and recipes, and POIs before villager
professions.

## Registration workflow

Most registry APIs follow the same call order:

```java
FACTORY.path("entry_path")
    // Configure the entry here.
    .register()
    // Add translations or inspect the registered entry here.
    .translate(MCLanguage.EN_US, "Display Name")
    .get();
```

Use configuration methods before `register()`. After `register()`, the common
operations are:

|           Method            |                             Result                              |
|:---------------------------:|:---------------------------------------------------------------:|
| `translate(language, text)` |             Adds text for language data generation              |
|           `get()`           | Returns the registered value while preserving its concrete type |
|       `identifier()`        |               Returns its namespaced `Identifier`               |
|       `resourceKey()`       |               Returns its registry `ResourceKey`                |
|  `collectsTo(collection)`   |            Adds the registered value to a collection            |

Translations declared with `translate(...)` are written when data generation
runs. The call does not edit a language file immediately.

### Items

Create an `ItemRegisterFactory` with your mod ID:

```java
public final class ModItems {
    private static final ItemRegisterFactory ITEMS =
        ItemRegisterFactory.ofNamespace(ExampleMod.MOD_ID);

    public static final Item RAW_SAPPHIRE = ITEMS.path("raw_sapphire")
        .properties(new Item.Properties())
        .register()
        .model(ItemModels.generated())
        .translate(MCLanguage.EN_US, "Raw Sapphire")
        .translate(MCLanguage.ZH_CN, "粗制蓝宝石")
        .get();

    public static final MagicWand MAGIC_WAND = ITEMS
        .path("magic_wand", MagicWand::new)
        .properties(new Item.Properties().fireResistant())
        .register()
        .model(ItemModels.handheld())
        .translate(MCLanguage.EN_US, "Magic Wand")
        .translate(MCLanguage.ZH_CN, "魔杖")
        .get();

    public static void initialize() {
    }
}
```

The custom item factory receives the configured `Item.Properties`, so a custom
item can use the normal Minecraft constructor shape:

```java
public final class MagicWand extends Item {
    public MagicWand(Properties properties) {
        super(properties);
    }
}
```

`properties(...)` is optional when the default `Item.Properties` is sufficient.

### Blocks and block items

`BlockRegisterFactory` registers a block together with its item form:

```java
public final class ModBlocks {
    private static final BlockRegisterFactory BLOCKS =
        BlockRegisterFactory.ofNamespace(ExampleMod.MOD_ID);

    public static final Block SAPPHIRE_BLOCK = BLOCKS.path("sapphire_block")
        .blockProperties(BlockBehaviour.Properties.of()
            .strength(3.0F, 6.0F)
            .sound(SoundType.METAL)
            .requiresCorrectToolForDrops())
        .blockItemProperties(new Item.Properties().fireResistant())
        .register()
        .model(BlockModels.cubeAll())
        .loot(LootTables.dropSelf())
        .translate(MCLanguage.EN_US, "Block of Sapphire")
        .translate(MCLanguage.ZH_CN, "蓝宝石块")
        .get();

    public static final GlowingBlock GLOWING_BLOCK = BLOCKS
        .path("glowing_block", GlowingBlock::new)
        .blockProperties(BlockBehaviour.Properties.of()
            .strength(2.0F)
            .sound(SoundType.ANVIL))
        .blockItemFactory(BlockItem::new)
        .register()
        .model(BlockModels.cubeAll())
        .loot(LootTables.dropSelf())
        .translate(MCLanguage.EN_US, "Glowing Block")
        .translate(MCLanguage.ZH_CN, "发光方块")
        .get();

    public static void initialize() {
    }
}
```

The block and block item use the same path by default. To give them different
IDs, use `path(blockId, itemId)` or
`path(blockId, itemId, customBlockFactory)`.

If you retain the `BlockPostRegistrable` returned by `register()`, use
`blockItem()` and `blockItemId()` to access the matching item and its ID.

### Block families

Start with an already registered base. Each selected shape adds one block and
one item in the factory's namespace. This example uses the sapphire block above.

```java
import io.github.piscescup.fabricmc.api.block.BlockFamilyMetadata;
import io.github.piscescup.fabricmc.api.block.FamilyData;

public static final BlockFamilyMetadata<Block> SAPPHIRE =
    BLOCKS.family("sapphire", SAPPHIRE_BLOCK)
        .slab()
        .stairs(options -> options.blockProperties(p -> p.strength(2.5F)))
        .wall()
        .register()
        .onSlab(slab -> slab.translate(MCLanguage.EN_US, "Sapphire Slab"))
        .generate(FamilyData.STONE.with(FamilyData.Rule.SHAPE_TAGS))
        .get();
```

`family(base)` uses the base path as the stem. The explicit stem above creates
`sapphire_slab`, `sapphire_stairs` and `sapphire_wall`. Each shape accepts
`path(...)`, `itemPath(...)`, `blockProperties(...)` and `blockItemProperties(...)`.
The item path follows the block path unless overridden. All selected IDs are
checked before the first registry write. A failed constructor can leave earlier
entries registered, so a batch can only be submitted once.

`SAPPHIRE.slab()`, `stairs()` and `wall()` return the concrete blocks. Accessing
an omitted shape throws `IllegalStateException` with the missing selection.
`variantBlocks()` and `variantItems()` return read-only lists in selection order,
excluding the base. Use them with `addEntries(...)` on a tag or `addItems(...)`
on a creative tab. The base and its data remain unchanged.

| Preset | Models and drops | Crafting | Stonecutting |
| --- | --- | --- | --- |
| `DECORATION` | Yes | No | No |
| `WOOD` | Yes | Yes | No |
| `STONE` | Yes | Yes | Yes |
| `CUT_ONLY` | Yes | No | Yes |

Skip `generate(...)` for registration alone. For custom data, call it once with
`FamilyData.of(...)` or extend a preset with `with(...)`. Both accept rules from
`FamilyData.Rule`. `SHAPE_TAGS` opts into the vanilla slab, stairs and wall block
tags, including `BlockTags.WALLS` for wall connections. Mining tags stay separate.
Enable the corresponding [data providers](#3-select-the-providers) for each rule.

Models reuse the base's single texture, including a `cubeAll()` override.
For hand-made or multi-texture models, omit `MODELS` and provide the models
separately. Recipe rules require an item for the base. See the
[test mod](pcmc-dev-lib-test/src/main/java/io/github/piscescup/fabricmc/testblocks/TestBlocks.java)
and [Chinese guide](docs/block-family.zh-CN.md) for complete examples.

### Models and block drops

Declare models and block loot after `register()`. These declarations retain
the concrete entry type and can be combined with translations in any order.
The client model generators run only during client-enabled data generation.

```java
import io.github.piscescup.fabricmc.api.loot.LootTables;
import io.github.piscescup.fabricmc.api.model.BlockModels;
import io.github.piscescup.fabricmc.api.model.ItemModels;

public static final Item RUBY = ITEMS.path("ruby")
    .register()
    .model(ItemModels.generated())
    .get();

public static final Block RUBY_BLOCK = BLOCKS.path("ruby_block")
    .register()
    .model(BlockModels.cubeAll())
    .loot(LootTables.dropSelf())
    .get();
```

Supply `textures/item/ruby.png` and `textures/block/ruby_block.png` under
`src/main/resources/assets/<modid>/`. The generated pack contains two item
definitions under `items/`, two models under `models/item/` and `models/block/`,
one blockstate and one table under `data/<modid>/loot_table/blocks/`.
The block item references the block model by default. To use a different
inventory appearance, add `.itemModel(ItemModels.generated())` to the block.
This uses the actual item ID even when the two registration paths differ.

| Declaration | Default behavior |
| --- | --- |
| `ItemModels.generated()`, `handheld()`, `handheldRod()` | One sprite at `item/<path>` using the chosen item template |
| `ItemModels.layered("base", "overlay")` | Two or three sprites in layer order |
| `BlockModels.cubeAll()` | One sprite at `block/<path>` on all six faces |
| `BlockModels.familyMember(base)` | A slab, stairs or wall reusing a single-texture base |
| `BlockModels.cubeBottomTop()` | Sprites ending in `_bottom`, `_top` and `_side` |
| `BlockModels.column()`, `rotatedPillar()` | Side and end sprites ending in `_side` and `_top`. The rotated form requires `AXIS` |
| `BlockModels.cross()` | Untinted cross with a flat inventory model using the same sprite |
| `BlockModels.booleanCube(BlockStateProperties.LIT, "_on")` | Base model for false, suffixed model and sprite for true. The block must have the given property |
| `ItemModels.existing(id)`, `BlockModels.existing(id)` | Reference a model such as `examplemod:block/workbench` supplied by another declaration or by hand |

Overrides return new declarations. Plain sprite paths are relative to the
entry's `item/` or `block/` directory. A namespaced string or an `Identifier`
specifies an exact sprite ID. Omit `textures/` and `.png`.

```java
var wand = ItemModels.handheld().texture("tools/ruby_wand");
var gem = BlockModels.cubeBottomTop().top("gem_top").side("minecraft:block/stone").bottom("gem_base");
var pillar = BlockModels.rotatedPillar().side("striped").end("rings");
```

For block drops, choose `LootTables.dropSelf()`, `dropOther(item)`, `ore(item)`,
`silkTouchOnly()` or `empty()`. Ore drops use the vanilla Silk Touch and Fortune
rules. Silk Touch in `ore(...)` requires a linked block item. Use a custom rule
if the item factory produces an independent `Item`. An empty table intentionally
drops nothing. For a custom rule, use
`LootTables.custom((provider, block) -> provider.createSlabItemTable(block))`
on a slab. Blocks configured without a loot table should omit `loot(...)`.

#### Reuse a state model for another item

This lamp uses `block/preview_lamp.png` when off and `block/preview_lamp_on.png`
when lit. The inventory item and the block have different IDs. The separate
icon reuses the lit model without generating another model or requiring an
extra texture.

```java
private static Identifier id(String path) {
    return Identifier.fromNamespaceAndPath(ExampleMod.MOD_ID, path);
}

public static final RedstoneLampBlock LAMP = BLOCKS
    .path(id("preview_lamp"), id("lamp_in_hand"), RedstoneLampBlock::new)
    .register()
    .model(BlockModels.booleanCube(BlockStateProperties.LIT, "_on"))
    .loot(LootTables.dropSelf())
    .get();

public static final Item LIT_ICON = ITEMS.path("lit_icon")
    .register()
    .model(ItemModels.existing(id("block/preview_lamp_on")))
    .get();
```

The generated `items/lamp_in_hand.json` references the off model. The block
loot table drops `lamp_in_hand`. The model declaration controls appearance
only. Configure light emission separately on the block properties.

### Creative mode tabs

```java
public final class ModCreativeTabs {
    private static final CreativeModeTabRegisterFactory TABS =
        CreativeModeTabRegisterFactory.ofNamespace(ExampleMod.MOD_ID);

    public static final CreativeModeTab MAIN = TABS.path("main")
        .iconFromItem(ModItems.RAW_SAPPHIRE)
        .addItems(ModItems.RAW_SAPPHIRE, ModItems.MAGIC_WAND)
        .add(ModBlocks.SAPPHIRE_BLOCK)
        .register()
        .translate(MCLanguage.EN_US, "Example Mod")
        .translate(MCLanguage.ZH_CN, "示例模组")
        .get();

    public static void initialize() {
    }
}
```

Useful tab options include:

- `position(row, column)` to choose a menu position. Call this before other tab
  appearance options.
- `icon(supplier)` or `iconFromItem(item)` to set the icon.
- `add(...)`, `addItem(...)`, `addItems(...)`, and `addStack(...)` to add
  contents.
- `noScrollBar()`, `hideTitle()`, and `alignedRight()` to change the layout.
- `background(path)` or `backgroundWithDefaultNamespace(path)` to select a
  background texture.

### Tags

#### Declaring a custom tag

Choose a factory for the registry targeted by the tag:

```java
public final class ModTags {
    private static final TagKeyRegisterFactory<Item> ITEM_TAGS =
        TagKeyRegisterFactory.itemsTagOfNamespace(ExampleMod.MOD_ID);

    public static final TagKey<Item> SAPPHIRES = ITEM_TAGS.path("sapphires")
        .addEntries(ModItems.RAW_SAPPHIRE)
        .register()
        .get();

    public static void initialize() {
    }
}
```

Convenience factories are available for common registries, including
`itemsTagOfNamespace`, `blocksTagOfNamespace`, `entitiesTagOfNamespace`,
`poiTagOfNamespace`, `damageTypesTagOfNamespace`, and
`villagerTradeTagOfNamespace`.

For another registry, use
`TagKeyRegisterFactory.ofNamespace(MOD_ID, registryKey)`.

#### Adding to a vanilla tag

Use the factory for the mod contributing the members. The tag keeps its own
namespace, and data generation picks up only that mod's contributions.

```java
private static final TagKeyRegisterFactory<Block> BLOCK_TAGS =
    TagKeyRegisterFactory.blocksTagOfNamespace(ExampleMod.MOD_ID);

public static final TagKey<Block> MINEABLE_WITH_PICKAXE =
    BLOCK_TAGS.extend(BlockTags.MINEABLE_WITH_PICKAXE)
        .addEntries(ModBlocks.SAPPHIRE_BLOCK)
        .register()
        .get();

public static final TagKey<Block> NEEDS_IRON_TOOL =
    BLOCK_TAGS.extend(BlockTags.NEEDS_IRON_TOOL)
        .addEntries(ModBlocks.SAPPHIRE_BLOCK)
        .register()
        .get();
```

Tag members can be supplied in several forms:

|                       Method                       |                    Use                    |
|:--------------------------------------------------:|:-----------------------------------------:|
|    `addEntry(value)` / `addEntries(values...)`     |           Add registered values           |
|                 `add(identifier)`                  |       Add a member by namespaced ID       |
| `addRegistryKey(key)` / `addRegistryKeys(keys...)` |             Add registry keys             |
|         `addTag(tag)` / `addTags(tags...)`         | Include other tags from the same registry |

All keys and nested tags passed to one declaration must target the same
registry as that tag. A completed tag declaration exposes `get()`,
`identifier()`, `tagResourceKey()`, `translate(...)` and `collectsTo(...)`.
Use `tagResourceKey()` for the target registry. Entry metadata and `resourceKey()`
are specific to registry entries.

### Recipes

Use one `RecipeRegisterFactory` per mod. The path sets the recipe ID in that
namespace. Each call starts a new declaration, even when several recipes
produce the same item. Register each declaration once and enable
`recipesProvider()` in the data generator.

```java
import io.github.piscescup.fabricmc.api.recipe.RecipeRegisterFactory;

public final class ModRecipes {
    private static final RecipeRegisterFactory RECIPES =
        RecipeRegisterFactory.ofNamespace(ExampleMod.MOD_ID);

    public static void initialize() {
        RECIPES.shaped("sapphire_block", RecipeCategory.BUILDING_BLOCKS, ModBlocks.SAPPHIRE_BLOCK)
            .pattern("SSS")
            .pattern("SSS")
            .pattern("SSS")
            .define('S', ModItems.RAW_SAPPHIRE)
            .unlockedBy("has_sapphire", ModItems.RAW_SAPPHIRE)
            .register();

        RECIPES.shapeless("sapphires_from_block", RecipeCategory.MISC, ModItems.RAW_SAPPHIRE, 9)
            .requires(ModBlocks.SAPPHIRE_BLOCK)
            .unlockedBy("has_block", ModBlocks.SAPPHIRE_BLOCK)
            .register();

        RECIPES.smelting("sapphire_from_smelting", RecipeCategory.MISC, ModItems.RAW_SAPPHIRE)
            .requires(ModBlocks.GLOWING_BLOCK)
            .experience(0.7F)
            .unlockedBy("has_glowing_block", ModBlocks.GLOWING_BLOCK)
            .register();

        RECIPES.stonecutting("sapphires_from_cutting", RecipeCategory.MISC, ModItems.RAW_SAPPHIRE, 4)
            .requires(ModBlocks.GLOWING_BLOCK)
            .unlockedBy("has_glowing_block", ModBlocks.GLOWING_BLOCK)
            .register();
    }
}
```

| Method | Inputs and options |
| --- | --- |
| `shaped` | Use `pattern` and `define` for the grid. Set `showNotification(false)` to hide the unlock notification. |
| `shapeless` | Add ingredients with `requires`. Use `requires(item, count)` for repeated slots. |
| `smelting` | One input. Defaults to 200 ticks. |
| `blasting` | One input. Defaults to 100 ticks. |
| `smoking` | One input, food category. Defaults to 100 ticks. |
| `campfireCooking` | One input, food category. The 26.2 codec defaults to 100 ticks. Use `cookingTime(600)` for 30 seconds at 20 TPS. |
| `stonecutting` | One input. The optional fourth argument sets the output count. Minecraft 26.2 ignores `group` for this type. |

Cooking and stonecutting accept exactly one `requires(...)` call with an item,
block, item tag or `Ingredient`. Cooking supports `experience(float)` (default
zero) and `cookingTime(int)` in ticks. Smelting and blasting map `FOOD` to
`CookingBookCategory.FOOD`, `BUILDING_BLOCKS` to `BLOCKS`, and everything else
to `MISC`. To override this mapping, pass the cooking category before the
result, as in `RECIPES.blasting(path, category, CookingBookCategory.BLOCKS, result)`.

A shapeless `ItemStack` result captures its item, count and component changes
when declared. An explicit count overrides only the quantity. Use
`ItemStackTemplate` when item components have yet to be bound.

#### Unlock conditions

Supply at least one unlock condition. Names must be unique within each recipe
across all overloads. Minecraft reserves `has_the_recipe` and treats separate
conditions as alternatives. Counts test one stack.

```java
.unlockedBy("has_wool", ItemTags.WOOL)                         // any non-empty stack
.unlockedBy("four_gems", ModItems.RAW_SAPPHIRE, 4)             // exactly four
.unlockedBy("two_wool", ItemTags.WOOL, MinMaxBounds.Ints.atLeast(2))
.unlockedBy("custom", context -> context.provider().has(Items.EMERALD))
```

A ready-made Minecraft `Criterion<?>` works too. A callback runs at generation
time with the current registries. For a caller-managed collection, use
`collectsTo(collection)` and call `register()` once on each collected declaration.

See [TestRecipes.java](pcmc-dev-lib-test/src/main/java/io/github/piscescup/fabricmc/testrecipes/TestRecipes.java)
for all seven recipe methods.

### Points of interest

A POI declaration requires matching block states, a ticket count, and a valid
range:

```java
public final class ModPoiTypes {
    private static final POIRegisterFactory POIS =
        POIRegisterFactory.ofNamespace(ExampleMod.MOD_ID);

    public static final ResourceKey<PoiType> SAPPHIRE_WORKSTATION =
        POIS.path("sapphire_workstation")
            .matchingStatesFrom(ModBlocks.SAPPHIRE_BLOCK)
            .maxTickets(1)
            .validRange(1)
            .register()
            .resourceKey();

    public static void initialize() {
    }
}
```

Use `matchingStates(set)` when only selected `BlockState` values should belong
to the POI. Use `matchingStatesFrom(block)` to include all possible states of a
block.

For a villager to acquire the POI as a job site, add its key to the vanilla
acquirable-job-site tag:

```java
public static final TagKey<PoiType> ACQUIRABLE_JOB_SITES =
    TagKeyRegisterFactory.poiTagOfNamespace(ExampleMod.MOD_ID)
        .extend(PoiTypeTags.ACQUIRABLE_JOB_SITE)
        .addRegistryKey(ModPoiTypes.SAPPHIRE_WORKSTATION)
        .register()
        .get();
```

### Villager trades and professions

Declare trades by villager level first. The `trade(...)` helper parameters are
the input item and count, output item and count, maximum uses, and villager XP:

```java
import static io.github.piscescup.fabricmc.api.trade.VillagerLevelTradeBuilder.trade;

public final class ModVillagerTrades {
    public static final VillagerProfessionTradesPostRegistrable GEM_TRADES =
        VillagerProfessionTradesRegisterFactory.create()
            .novice(level -> level
                .add(
                    "coal_for_emerald",
                    trade(Items.COAL, 16, Items.EMERALD, 1, 16, 2)
                )
            )
            .novice(level -> level
                .add(
                    "emerald_for_sapphire",
                    trade(Items.EMERALD, 4, ModItems.RAW_SAPPHIRE, 1, 12, 5)
                )
                .amount(2)
                .allowDuplicates(false)
            )
            .master(level -> level
                .add(
                    "sapphire_for_diamond",
                    trade(ModItems.RAW_SAPPHIRE, 8, Items.DIAMOND, 1, 4, 30)
                )
                .amount(1)
            )
            .register();

    private ModVillagerTrades() {
    }
}
```

Both `novice` callbacks run in order on the same builder when the profession
uses this declaration. Both trades enter the same pool. Each trade path must
be unique within its level. If several callbacks set `amount` or another
selection option, the last explicit value for that option wins.

The same rules apply to `apprentice`, `journeyman`, `expert`, and `master`.

- `add(path, trade)` declares a trade.
- `include(tradeKey)` includes an existing trade.
- `includeTag(tagKey)` includes trades from a trade tag.
- `amount(number)` controls how many offers are selected.
- `allowDuplicates(boolean)` controls repeated selection.
- `randomSequence(identifier)` selects the random sequence used for selection.

Then register the profession and attach the completed trade declaration:

```java
public final class ModVillagerProfessions {
    private static final VillagerProfessionRegisterFactory PROFESSIONS =
        VillagerProfessionRegisterFactory.ofNamespace(ExampleMod.MOD_ID);

    public static final VillagerProfession GEM_TRADER = PROFESSIONS
        .path("gem_trader")
        .heldJobSite(ModPoiTypes.SAPPHIRE_WORKSTATION)
        .workSound(SoundEvents.ANVIL_USE)
        .tradeSetsByLevel(ModVillagerTrades.GEM_TRADES)
        .register()
        .translate(MCLanguage.EN_US, "Gem Trader")
        .translate(MCLanguage.ZH_CN, "宝石商人")
        .get();

    public static void initialize() {
    }
}
```

Optional profession settings include `acquirableJobSite(...)`,
`requestedItems(...)`, and `secondaryPoi(...)`.

## Data generation

Run data generation to create JSON files from the declarations and callbacks
selected by your collector. The generated pack references PNGs supplied by the mod.

### 1. Enable Fabric data generation

In the consuming mod's `build.gradle.kts`:

```kotlin
fabricApi {
    configureDataGeneration {
        client = true
    }
}
```

### 2. Add the data-generator entrypoint

Add or merge the `fabric-datagen` entry in `fabric.mod.json`:

```json
{
  "entrypoints": {
    "main": [
      "com.example.examplemod.ExampleMod"
    ],
    "fabric-datagen": [
      "com.example.examplemod.ExampleDataGenerator"
    ]
  }
}
```

### 3. Select the providers

```java
import io.github.piscescup.fabricmc.datagen.DataGeneratorCollectors;
import io.github.piscescup.fabricmc.datagen.ValidationMode;

public final class ExampleDataGenerator implements DataGeneratorEntrypoint {
    private final DataGeneratorCollectors collectors =
        DataGeneratorCollectors.of(ExampleMod.MOD_ID)
            .allLanguagesProvider()
            .allTagsProvider()
            .recipesProvider()
            .modelsProvider()
            .lootTablesProvider()
            .validate(ValidationMode.STRICT);

    @Override
    public void onInitializeDataGenerator(FabricDataGenerator generator) {
        FabricDataGenerator.Pack pack = generator.createPack();
        collectors.generate(pack);
    }

    @Override
    public void buildRegistry(RegistrySetBuilder registryBuilder) {
        collectors.buildRegistry(registryBuilder);
    }
}
```

Use the same mod ID as the registration factories. Automatic discovery takes
place on the first call to `generate` or `buildRegistry`. Only nonempty languages
and registries with collected tag members are discovered. Extending a vanilla
tag contributes to its original namespace. Explicit selections and callbacks
merge with automatic selections, including the villager trade tag provider.

For custom data sources, `configuration()` still accepts the original four
holders. The new `modelsHolder(...)` and `lootTablesHolder(...)` are optional.
Implement `registries()` on custom tag holders to support discovery.

|       Provider call        |                Generated data                 |
|:--------------------------:|:---------------------------------------------:|
| `allLanguagesProvider()` | Every language with registered translations |
| `allTagsProvider()` | Every registry with collected tag members |
|  `langProvider(language)`  |      One language file for that language      |
| `tagProvider(registryKey)` |            Tags for that registry             |
|    `recipesProvider()`     | Collected recipes, callbacks and advancements |
| `modelsProvider()` | Blockstates, item definitions and models |
| `lootTablesProvider()` | Block loot tables |
| `villagerTradesProvider()` |  Villager trades, trade sets, and trade tags  |

Configure one collector before Fabric calls either entrypoint method.
`generate(pack)` and `buildRegistry(builder)` can run concurrently. The first
call closes configuration and prepares one shared trade snapshot. Mods with
villager trades should also select `.villagerTradesProvider()` and keep the
`buildRegistry` override.

### 4. Extend the selected providers

Each language and registry gets one provider per collector. Repeated selections
append callbacks in order. Registered data is written first. Use the callback
to add translations to a language already selected in that pack. A separate
`pack.addProvider(...)` targeting the same output can still conflict.

```java
DataGeneratorCollectors.of(ExampleMod.MOD_ID)
    .langProvider(MCLanguage.EN_US)
    .langProvider(MCLanguage.EN_US, (lookup, lang) ->
        lang.add("gui.examplemod.title", "Gem Workshop"))
    .langProvider(MCLanguage.EN_US, (lookup, lang) ->
        lang.add("tooltip.examplemod.trade", "Trade with a gem trader"))
    .tagProvider(Registries.ITEM, tags ->
        tags.tag(ModTags.SAPPHIRES).add(tags.key(Items.EMERALD)))
    .recipesProvider(ExampleDataGenerator::extraRecipes)
    .villagerTradesProvider(trades -> trades.addTrade(
        TagKey.create(Registries.VILLAGER_TRADE,
            Identifier.fromNamespaceAndPath(ExampleMod.MOD_ID, "gem_trader/level_1")),
        ResourceKey.create(Registries.VILLAGER_TRADE,
            Identifier.fromNamespaceAndPath(ExampleMod.MOD_ID, "gem_trader/1/paper_for_emerald")),
        VillagerLevelTradeBuilder.trade(Items.PAPER, 16, Items.EMERALD, 1, 12, 2)
    ));
```

Use `context.provider()` to call the active Minecraft provider. Its helpers
share the same output as the registered recipes. For a custom builder, pass
`context.output()` to its save method during the callback.

```java
private static void extraRecipes(RecipeGenerationContext context) {
    context.provider().twoByTwoPacker(
        RecipeCategory.BUILDING_BLOCKS, ModBlocks.GLOWING_BLOCK, ModItems.RAW_SAPPHIRE
    );
}
```

| Callback | Parameters and operations |
| --- | --- |
| `langProvider(language, callback)` | Fabric's registry lookup and `TranslationBuilder` |
| `tagProvider(registry, callback)` | `TagGenerationContext<T>` exposes `registryLookup()`, `key(value)` and a native `TagAppender<T>` via `tag(tagKey)` |
| `recipesProvider(callback)` | `RecipeGenerationContext` exposes `provider()`, `holderGetter(...)`, `registryLookup()` and `output()` |
| `modelsProvider(callback)` | Register `blocks(generator -> ...)` and `items(generator -> ...)` on the same model provider |
| `lootTablesProvider(callback)` | The native `BlockLootSubProvider` with helpers such as `dropSelf(block)` and `add(block, builder)` |
| `villagerTradesProvider(callback)` | `VillagerTradeGenerationContext` accepts `addTrade`, `addTradeSet` and `addLevel` |

Use `addTrade(tag, key, trade)` to extend an existing level. `addLevel` generates
a new level's data. The profession must reference that trade set to use it in
game. An explicit `tagProvider(Registries.VILLAGER_TRADE, ...)` shares the trade
tag provider. Duplicate translation keys, recipe IDs, trade IDs or trade-set IDs
fail generation, so give each new entry a distinct key.

See [the runnable example](pcmc-dev-lib-test/src/main/java/io/github/piscescup/fabricmc/TestDataGen.java)
for a native 2×2 recipe and a trade added to an existing profession.

Use native callbacks for special cases without adding another model or loot
provider. Give each model, item definition, blockstate and loot table one owner.

```java
DataGeneratorCollectors.of(ExampleMod.MOD_ID)
    .modelsProvider(models -> models
        .blocks(blocks -> blocks.createDoor(ModBlocks.WORKSHOP_DOOR))
        .items(items -> items.generateFlatItem(ModItems.HAMMER, ModelTemplates.FLAT_HANDHELD_ITEM)))
    .lootTablesProvider(loot -> loot.add(ModBlocks.WORKSHOP_DOOR, loot::createDoorTable));
```

### 5. Validate the generated pack

`validate(ValidationMode.NONE)` is the default. `WARN` logs additional problems
and `STRICT` fails generation. Minecraft and Fabric checks still apply in every
mode, including duplicate definitions and any separate Fabric strict flag.

- Check for collected languages, tag registries, recipes, models and block drops with no selected provider.
- Compare translation keys across selected languages after callbacks. Detect tag cycles within each generated registry, including optional references.
- With `modelsProvider()`, check for missing item definitions, blockstates, profession textures and local model or sprite references in generated files.
- With `lootTablesProvider()`, check each local block with a local loot table ID.

The sapphire, wand, block and profession examples above use these files under
`src/main/resources/assets/examplemod/textures/` when enabled together.

```text
item/raw_sapphire.png
item/magic_wand.png
block/sapphire_block.png
block/glowing_block.png
entity/villager/profession/gem_trader.png
```

Checks use this run's output and files packaged in the mod's resource roots.
They skip foreign namespaces and old files in the generated output directory.
Use `.externalResource("assets/examplemod/models/item/handmade.json")` for
an exact path supplied separately. Each checked provider validates its own
batch before writing. Earlier providers can already have written files.

### 6. Run data generation

```shell
./gradlew runDatagen
```

In this repository, the example/test mod can be generated with:

```shell
./gradlew :pcmc-dev-lib-test:runDatagen
```

If a run fails after some providers have written files, the previous
`.cache` can disagree with the output on disk. After correcting the error,
move the generated output directory aside and rerun data generation into
an empty directory. Compare the results before discarding the backup.

## Utils

### Identifier path utilities

`IdentifierUtils` preserves the namespace while adding path segments:

```java
Identifier id = Identifier.fromNamespaceAndPath("examplemod", "oak_table");

Identifier parent = IdentifierUtils.resolveParentPath(
    id,
    "furniture",
    "tables"
);
// examplemod:furniture/tables/oak_table

Identifier child = IdentifierUtils.resolveSubPath(
    id,
    "models",
    "inventory"
);
// examplemod:oak_table/models/inventory
```

## Common mistakes

- Forgetting to call each declaration class's `initialize()` method from the
  mod initializer.
- Calling `register()` more than once on the same registration declaration.
- Trying to call configuration methods after `register()`.
- Reusing the same namespace and path for two entries in the same registry.
- Creating a recipe without an unlock criterion.
- Passing a registry key or nested tag from a different registry to a tag
  declaration.
- Expecting `translate`, tag, recipe, or trade declarations to create JSON
  without running data generation.
- Registering a villager profession before its POI and trade declarations are
  available.

## Development commands

Build all modules:

```shell
./gradlew buildAll
```

Publish the current version to Maven Local:

```shell
./gradlew publishAllToMavenLocal
```

Run the example/test client:

```shell
./gradlew :pcmc-dev-lib-test:runClient
```

## Development status

|                Area                |  Status   |
|:----------------------------------:|:---------:|
|         Item registration          | Available |
| Block and block-item registration  | Available |
|   Creative mode tab registration   | Available |
|      Language data generation      | Available |
|     Item and block model generation | Available |
|      Block loot table generation    | Available |
|      Data generation validation     | Available |
|       Recipe data generation       | Available |
|          POI registration          | Available |
| Villager profession and trade APIs | Available |
|   Tag declaration and generation   | Available |
|          Command helpers           |  Planned  |

The status table describes the current development direction and is not a
stability guarantee.
