# BlockFamily 批量注册

适用于 Minecraft 26.2 和 Java 25。给出已经注册的基块，选好台阶、楼梯和墙，调用一次 `register()`。可选的 `generate(...)` 收集数据生成规则，`get()` 返回只读的 [BlockFamilyMetadata](../pcmc-dev-lib-core/src/main/java/io/github/piscescup/fabricmc/api/block/BlockFamilyMetadata.java)。[测试模组](../pcmc-dev-lib-test/src/main/java/io/github/piscescup/fabricmc/testblocks/TestBlocks.java) 包含可运行的完整示例。

## 从基块派生建筑方块

假设 `BLOCKS` 是当前模组的 [BlockRegisterFactory](../pcmc-dev-lib-core/src/main/java/io/github/piscescup/fabricmc/api/block/BlockRegisterFactory.java)，`MARBLE_BRICKS` 已通过 `BLOCKS.path("marble_bricks")` 注册并声明了 `BlockModels.cubeAll()`。

```java
import io.github.piscescup.fabricmc.api.block.BlockFamilyMetadata;
import io.github.piscescup.fabricmc.api.block.FamilyData;
import static io.github.piscescup.fabricmc.api.block.FamilyData.Rule.SHAPE_TAGS;

public static final BlockFamilyMetadata<Block> MARBLE_FAMILY =
    BLOCKS.family("marble_brick", MARBLE_BRICKS)
        .slab()
        .stairs()
        .wall()
        .register()
        .onSlab(slab -> slab
            .translate(MCLanguage.EN_US, "Marble Brick Slab")
            .translate(MCLanguage.ZH_CN, "大理石砖台阶"))
        .generate(FamilyData.STONE.with(SHAPE_TAGS))
        .get();
```

`family(base)` 直接使用基块路径。`family("marble_brick", MARBLE_BRICKS)` 可以让复数形式的 `marble_bricks` 派生出单数形式的 `marble_brick_slab`。所有变体均使用 `BLOCKS` 的命名空间。基块可以来自其他模组或原版，原有的注册、属性与数据保持不变。

| 选择 | 默认方块与物品路径 | 读取结果 | 工作台 | 切石机 |
| --- | --- | --- | --- | --- |
| `.slab()` | `marble_brick_slab` | `SlabBlock` | 3 块 → 6 个 | 1 块 → 2 个 |
| `.stairs()` | `marble_brick_stairs` | `StairBlock` | 6 块 → 4 个 | 1 块 → 1 个 |
| `.wall()` | `marble_brick_wall` | `WallBlock` | 6 块 → 6 个 | 1 块 → 1 个 |

只想注册时可以写 `.register().get()`。多次调用注册后阶段的 `get()` 返回同一对象。读取方块不会再次注册或生成数据。

```java
SlabBlock slab = MARBLE_FAMILY.slab();
StairBlock stairs = MARBLE_FAMILY.stairs();
WallBlock wall = MARBLE_FAMILY.wall();
```

## 只选需要的成员

```java
public static final BlockFamilyMetadata<Block> LIMESTONE_FAMILY =
    BLOCKS.family(LIMESTONE)
        .slab()
        .stairs(v -> v
            .path("limestone_steps")
            .itemPath("limestone_steps_item")
            .blockProperties(p -> p.strength(2.5F))
            .blockItemProperties(p -> p.fireResistant()))
        .register()
        .generate(FamilyData.STONE)
        .get();
```

- `VariantOptions` 的回调在批量注册准备阶段执行。每个方块从基块独立复制属性，配套物品从新的 `Item.Properties` 开始。可以按顺序应用多个属性变换。
- 默认物品路径跟随最终方块路径。指定 `itemPath` 后，配方、掉落和物品模型使用实际物品，翻译仍与方块共用。变体默认拥有独立的翻译键与掉落表。
- `onSlab`、`onStairs`、`onWall` 接收原有的 [BlockPostRegistrable](../pcmc-dev-lib-core/src/main/java/io/github/piscescup/fabricmc/api/block/BlockPostRegistrable.java)。可以翻译、读取 `blockItem()` 或手写预设未覆盖的资源。

这个家族没有选择墙，注册和数据生成都能完成。显式调用 `LIMESTONE_FAMILY.wall()` 或 `onWall(...)` 时抛出 `IllegalStateException`。以 `example` 命名空间为例，错误消息如下。

```text
Block family 'example:limestone' has no wall. Add .wall() before .register().
```

三个读取方法在内部复用私有泛型方法 `requireVariant`。需要传递读取操作时，可直接使用方法引用，例如 `FailableFunction<BlockFamilyMetadata<?>, WallBlock, IllegalStateException> wallOf = BlockFamilyMetadata::wall`。

### 整组使用

`base()` 保留基块的具体类型。`variantBlocks()` 与 `variantItems()` 是只读列表，仅包含已选变体，按声明顺序逐项对应，不含基块。

```java
TABS.path("building")
    .iconFromItem(MARBLE_FAMILY.base())
    .add(MARBLE_FAMILY.base())
    .addItems(MARBLE_FAMILY.variantItems())
    .register();

TagKeyRegisterFactory.blocksTagOfNamespace(MOD_ID)
    .extend(BlockTags.MINEABLE_WITH_PICKAXE)
    .addEntries(MARBLE_FAMILY.variantBlocks())
    .register();
```

## 组合生成规则

[FamilyData](../pcmc-dev-lib-core/src/main/java/io/github/piscescup/fabricmc/api/block/FamilyData.java) 提供四个不可变预设。每次声明最多调用一次 `generate(...)`，只处理本次注册的成员。

| 预设 | 模型 | 掉落 | 合成 | 切石 |
| --- | --- | --- | --- | --- |
| `DECORATION` | ✓ | ✓ | — | — |
| `WOOD` | ✓ | ✓ | ✓ | — |
| `STONE` | ✓ | ✓ | ✓ | ✓ |
| `CUT_ONLY` | ✓ | ✓ | — | ✓ |

`FamilyData.of(...)` 选择规则，`with(...)` 在原有规则上增加选项并返回新对象。重复选择同一规则只执行一次。使用 `import static io.github.piscescup.fabricmc.api.block.FamilyData.Rule.*;` 后，可在模组内声明常用组合。

```java
static final FamilyData MODELS_ONLY = FamilyData.of(MODELS);
static final FamilyData RECIPES_ONLY = FamilyData.of(CRAFTING, STONECUTTING);
static final FamilyData CUSTOM_MODELS = FamilyData.of(LOOT, CRAFTING, STONECUTTING);
static final FamilyData TAGGED_WOOD = FamilyData.WOOD.with(SHAPE_TAGS);
```

| 规则 | 行为 | [需要启用的生成器](../pcmc-dev-lib-datagen/src/main/java/io/github/piscescup/fabricmc/datagen/DataGeneratorCollectors.java) |
| --- | --- | --- |
| `MODELS` | 生成方块状态、模型和默认物品定义。显式声明的物品模型优先 | `.modelsProvider()` |
| `LOOT` | 单层台阶掉一个，双层掉两个，楼梯和墙掉自身 | `.lootTablesProvider()` |
| `CRAFTING` | 从基块物品合成，配方路径为变体方块路径 | `.recipesProvider()` |
| `STONECUTTING` | 切石路径为 `<变体路径>_from_<基块路径>_stonecutting` | `.recipesProvider()` |
| `SHAPE_TAGS` | 仅将已选成员加入对应的 `BlockTags.SLABS`、`STAIRS` 或 `WALLS` | `.tagProvider(Registries.BLOCK)` 或 `.allTagsProvider()` |

**形状标签需要显式选择。** 墙体连接会检查 `BlockTags.WALLS`，未启用 `SHAPE_TAGS` 时，可通过 [TagKeyRegisterFactory](../pcmc-dev-lib-core/src/main/java/io/github/piscescup/fabricmc/api/tag/TagKeyRegisterFactory.java) 手动补充。工具、采掘等级和木质专属标签继续单独管理。翻译使用 `.allLanguagesProvider()` 或对应语言的生成器。

**模型适用于单纹理基块。** 变体复用 `cubeAll()` 的实际纹理，包括显式覆盖。未声明基块模型时，使用基块的默认纹理路径。双层台阶引用基块模型，墙的默认物品使用 `_inventory` 模型。若基块使用已声明的多纹理或复杂状态模型，省略 `MODELS` 并提供自定义模型。手写模型时也可以单独调用 `BlockModels.familyMember(base)` 为某个单纹理变体生成资源。

**配方需要基块物品。** 两种配方都以取得基块物品作为解锁条件。若需要不同的输入或产量，省略对应规则并通过 `RecipeRegisterFactory` 单独声明。省略 `LOOT` 仅跳过生成，不会创建空掉落表。

## 批量注册多个颜色

Minecraft 26.2 已有 `net.minecraft.world.level.block.ColorCollection<T>`。`Blocks.CONCRETE` 的类型就是 `ColorCollection<Block>`。调用一次 `map` 即可把每个基块变成一个家族，返回 `ColorCollection<BlockFamilyMetadata<Block>>`。下例选择让混凝土变体也支持切石。

```java
var data = FamilyData.STONE.with(FamilyData.Rule.SHAPE_TAGS);

var families = Blocks.CONCRETE.map(base ->
    BLOCKS.family(base)
        .slab()
        .stairs()
        .register()
        .generate(data)
        .get()
);

SlabBlock redSlab = families.red().slab();
StairBlock blueStairs = families.pick(DyeColor.BLUE).stairs();
ColorCollection<SlabBlock> slabs = families.map(BlockFamilyMetadata::slab);
```

每个颜色执行一次 `register()`。例如红色基块派生出当前模组的 `red_concrete_slab` 和 `red_concrete_stairs`。自定义的 16 色基块可以通过 `ColorCollection.NAMES.map(name -> BLOCKS.path(name + "_limestone").register().get())` 预先注册，彩色木板则可选用 `FamilyData.WOOD`。只做几种颜色时，用 `EnumMap<DyeColor, ...>` 存实际需要的子集即可。

### 需要跨颜色的染色配方时

将同一形状的 16 种物品按颜色排列，交给原版的 `colorItemWithDye`。下面的 `collectors` 是已有的 [DataGeneratorCollectors](../pcmc-dev-lib-datagen/src/main/java/io/github/piscescup/fabricmc/datagen/DataGeneratorCollectors.java)，`slabs` 来自上例。方块已经注册完成，此处只声明配方。

```java
collectors.recipesProvider(context -> context.provider().colorItemWithDye(
    Items.DYE.asList(),
    slabs.map(Block::asItem).asList(),
    "concrete_slabs",
    RecipeCategory.BUILDING_BLOCKS
));
```

每种目标颜色只有一条无序配方，原料是对应的染料和另外 15 种颜色中任意一种台阶。一个形状只需 16 条配方，无需枚举 240 种有方向的颜色转换。只做部分颜色时，染料和物品两份列表应按相同的颜色子集和顺序筛选，至少要有两种颜色。全部 16 色各选台阶、楼梯时，仍需注册 32 个变体及其物品，生成逻辑只写一份。

## 注册和错误处理

[注册前接口](../pcmc-dev-lib-core/src/main/java/io/github/piscescup/fabricmc/api/block/BlockFamilyPreRegistrable.java) 只接受成员选择和配置。[内部实现](../pcmc-dev-lib-core/src/main/java/io/github/piscescup/fabricmc/api/block/BlockFamilyRegister.java) 检查基块已注册、选择非空、成员未重复，分别校验整批方块 ID 和物品 ID，再按顺序委托给已有的单方块注册器。方块和物品使用不同的注册表，可以同名。

提交后请勿重复调用 `register()`。如果构造器在写入中途失败，Minecraft 无法回滚已经写入的条目。[注册后接口](../pcmc-dev-lib-core/src/main/java/io/github/piscescup/fabricmc/api/block/BlockFamilyPostRegistrable.java) 负责数据声明和结果读取。避免手写与预设相同的模型、掉落表或配方，冲突时会报错。

运行 `./gradlew :pcmc-dev-lib-test:runDatagen` 可重新生成示例模组的资源。示例包含中英文翻译、物品栏、采掘标签、异名楼梯物品和完整石材预设。
