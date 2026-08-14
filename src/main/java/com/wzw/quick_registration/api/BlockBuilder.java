package com.wzw.quick_registration.api;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.List;
import java.util.function.Supplier;

/**
 * 方块快速构建器（适配Minecraft 1.21.1）
 * 提供按方块类型细致分类的构造方法
 */
public class BlockBuilder {
    private final QuickRegistrationAPI api;

    public BlockBuilder(QuickRegistrationAPI api) {this.api = api;}

    // ============================================================
    // 常用 BlockBehaviour.Properties 预设（1.21兼容版）
    // ============================================================

    /** 石头类方块属性（硬度3.0/抗爆3.0，需镐挖掘） */
    public static BlockBehaviour.Properties stoneLike() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.STONE)
                .instrument(NoteBlockInstrument.BASEDRUM)
                .requiresCorrectToolForDrops()
                .strength(3.0F, 3.0F);
    }

    /** 金属类方块属性（硬度5.0/抗爆6.0，需镐挖掘） */
    public static BlockBehaviour.Properties metalLike() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .instrument(NoteBlockInstrument.IRON_XYLOPHONE)
                .requiresCorrectToolForDrops()
                .strength(5.0F, 6.0F)
                .sound(SoundType.METAL);
    }

    /** 木头类方块属性（硬度2.0/抗爆3.0，需斧） */
    public static BlockBehaviour.Properties woodLike() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.WOOD)
                .instrument(NoteBlockInstrument.BASS)
                .strength(2.0F, 3.0F)
                .sound(SoundType.WOOD);
    }

    /** 土/沙类方块属性（硬度0.5，可徒手挖） */
    public static BlockBehaviour.Properties dirtLike() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.DIRT)
                .instrument(NoteBlockInstrument.SNARE)
                .strength(0.5F);
    }

    /** 沙子类方块属性（受重力） */
    public static BlockBehaviour.Properties sandLike() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.SAND)
                .instrument(NoteBlockInstrument.SNARE)
                .strength(0.5F)
                .sound(SoundType.SAND);
    }

    /** 玻璃类方块属性（不遮挡，无碰撞，硬度0.3） */
    public static BlockBehaviour.Properties glassLike() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.NONE)
                .instrument(NoteBlockInstrument.HAT)
                .strength(0.3F)
                .sound(SoundType.GLASS)
                .noOcclusion()
                .isValidSpawn((s, l, p, t) -> false)
                .isRedstoneConductor((s, l, p) -> false)
                .isSuffocating((s, l, p) -> false)
                .isViewBlocking((s, l, p) -> false);
    }

    /** 矿石方块属性（需镐挖掘） */
    public static BlockBehaviour.Properties oreLike(float hardness) {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.STONE)
                .instrument(NoteBlockInstrument.BASEDRUM)
                .requiresCorrectToolForDrops()
                .strength(hardness, 3.0F);
    }

    // ============================================================
    // 1. 普通方块 (Basic Block)
    // ============================================================

    /** 基础方块（石头类默认属性） */
    public DeferredBlock<Block> basic(String name) {
        return basic(name, stoneLike());
    }

    public DeferredBlock<Block> basic(String name, BlockBehaviour.Properties properties) {
        return api.getBlocks().register(name, () -> new Block(properties));
    }

    public <B extends Block> DeferredBlock<B> basic(String name, Supplier<B> supplier) {
        return api.getBlocks().register(name, supplier);
    }

    /**
     * 同时注册方块 + 对应的方块物品（一步到位）
     * @return 包含方块和物品的组合
     */
    public BlockWithItem<Block, BlockItem> basicWithItem(String name) {
        return basicWithItem(name, stoneLike());
    }

    public BlockWithItem<Block, BlockItem> basicWithItem(String name, BlockBehaviour.Properties blockProps) {
        return basicWithItem(name, blockProps, new Item.Properties());
    }

    public BlockWithItem<Block, BlockItem> basicWithItem(String name,
                                                         BlockBehaviour.Properties blockProps,
                                                         Item.Properties itemProps) {
        DeferredBlock<Block> block = basic(name, blockProps);
        DeferredItem<BlockItem> item = api.getItems().register(name,
                () -> new BlockItem(block.get(), itemProps));
        return new BlockWithItem<>(block, item);
    }

    public record BlockWithItem<B extends Block, I extends BlockItem>(
            DeferredBlock<B> block,
            DeferredItem<I> item
    ) {}

    // ============================================================
    // 通用：为任意已注册方块自动创建 BlockItem
    // ============================================================

    /**
     * 为已注册的方块自动创建对应的 BlockItem（使用默认物品属性）
     * @param block 已注册的方块
     * @return 对应的 BlockItem
     */
    public DeferredItem<BlockItem> withItem(DeferredBlock<?> block) {
        return withItem(block, new Item.Properties());
    }

    /**
     * 为已注册的方块自动创建对应的 BlockItem（自定义物品属性）
     * @param block 已注册的方块
     * @param itemProps 物品属性
     * @return 对应的 BlockItem
     */
    public DeferredItem<BlockItem> withItem(DeferredBlock<?> block, Item.Properties itemProps) {
        return api.getItems().register(block.getId().getPath(),
                () -> new BlockItem(block.get(), itemProps));
    }

    // ============================================================
    // 2. 发光方块 (Glowing Block)
    // ============================================================

    /** 发光方块（0-15光照等级） */
    public DeferredBlock<Block> glowing(String name, int lightLevel) {
        return glowing(name, stoneLike(), lightLevel);
    }

    public DeferredBlock<Block> glowing(String name, BlockBehaviour.Properties properties, int lightLevel) {
        return basic(name, properties.lightLevel(state -> lightLevel));
    }

    /** 发光方块 + 物品 */
    public BlockWithItem<Block, BlockItem> glowingWithItem(String name, int lightLevel) {
        DeferredBlock<Block> block = glowing(name, lightLevel);
        return new BlockWithItem<>(block, withItem(block));
    }

    // ============================================================
    // 3. 矿石方块 (Ore Block)
    // ============================================================

    /** 矿石方块（默认硬度3.0 - 1.21需使用自定义Supplier配置经验掉落） */
    public DeferredBlock<Block> ore(String name) {
        return ore(name, 3.0F);
    }

    public DeferredBlock<Block> ore(String name, float hardness) {
        // 1.21中矿石使用普通方块 + 战利品表配置经验掉落
        return basic(name, oreLike(hardness));
    }

    /** 深板岩矿石（硬度4.5，深板岩颜色/声音） */
    public DeferredBlock<Block> deepslateOre(String name) {
        return basic(name,
                BlockBehaviour.Properties.of()
                        .mapColor(MapColor.DEEPSLATE)
                        .instrument(NoteBlockInstrument.BASEDRUM)
                        .requiresCorrectToolForDrops()
                        .strength(4.5F, 3.0F)
                        .sound(SoundType.DEEPSLATE)
        );
    }

    /** 矿石 + 物品 */
    public BlockWithItem<Block, BlockItem> oreWithItem(String name) {
        DeferredBlock<Block> block = ore(name);
        return new BlockWithItem<>(block, withItem(block));
    }

    public BlockWithItem<Block, BlockItem> oreWithItem(String name, float hardness) {
        DeferredBlock<Block> block = ore(name, hardness);
        return new BlockWithItem<>(block, withItem(block));
    }

    /** 深板岩矿石 + 物品 */
    public BlockWithItem<Block, BlockItem> deepslateOreWithItem(String name) {
        DeferredBlock<Block> block = deepslateOre(name);
        return new BlockWithItem<>(block, withItem(block));
    }

    // ============================================================
    // 4. 方块变体 - 台阶 (Slab)
    // ============================================================

    public DeferredBlock<SlabBlock> slab(String name) {
        return slab(name, stoneLike());
    }

    public DeferredBlock<SlabBlock> slab(String name, BlockBehaviour.Properties properties) {
        return api.getBlocks().register(name, () -> new SlabBlock(properties));
    }

    /** 台阶 + 物品 */
    public BlockWithItem<SlabBlock, BlockItem> slabWithItem(String name) {
        DeferredBlock<SlabBlock> block = slab(name);
        return new BlockWithItem<>(block, withItem(block));
    }

    public BlockWithItem<SlabBlock, BlockItem> slabWithItem(String name, BlockBehaviour.Properties properties) {
        DeferredBlock<SlabBlock> block = slab(name, properties);
        return new BlockWithItem<>(block, withItem(block));
    }

    // ============================================================
    // 5. 方块变体 - 楼梯 (Stairs)
    // ============================================================

    public DeferredBlock<StairBlock> stairs(String name, Supplier<BlockState> baseState) {
        return api.getBlocks().register(name,
                () -> new StairBlock(baseState.get(),
                        BlockBehaviour.Properties.ofFullCopy(baseState.get().getBlock())));
    }

    public DeferredBlock<StairBlock> stairs(String name, BlockBehaviour.Properties properties, Supplier<BlockState> baseState) {
        return api.getBlocks().register(name,
                () -> new StairBlock(baseState.get(), properties));
    }

    /** 楼梯 + 物品 */
    public BlockWithItem<StairBlock, BlockItem> stairsWithItem(String name, Supplier<BlockState> baseState) {
        DeferredBlock<StairBlock> block = stairs(name, baseState);
        return new BlockWithItem<>(block, withItem(block));
    }

    // ============================================================
    // 6. 方块变体 - 墙 (Wall)
    // ============================================================

    public DeferredBlock<WallBlock> wall(String name) {
        return wall(name, stoneLike());
    }

    public DeferredBlock<WallBlock> wall(String name, BlockBehaviour.Properties properties) {
        return api.getBlocks().register(name, () -> new WallBlock(properties));
    }

    /** 墙 + 物品 */
    public BlockWithItem<WallBlock, BlockItem> wallWithItem(String name) {
        DeferredBlock<WallBlock> block = wall(name);
        return new BlockWithItem<>(block, withItem(block));
    }

    public BlockWithItem<WallBlock, BlockItem> wallWithItem(String name, BlockBehaviour.Properties properties) {
        DeferredBlock<WallBlock> block = wall(name, properties);
        return new BlockWithItem<>(block, withItem(block));
    }

    // ============================================================
    // 7. 方块变体 - 栅栏 (Fence)
    // ============================================================

    public DeferredBlock<FenceBlock> fence(String name) {
        return fence(name, woodLike());
    }

    public DeferredBlock<FenceBlock> fence(String name, BlockBehaviour.Properties properties) {
        return api.getBlocks().register(name, () -> new FenceBlock(properties));
    }

    /** 栅栏 + 物品 */
    public BlockWithItem<FenceBlock, BlockItem> fenceWithItem(String name) {
        DeferredBlock<FenceBlock> block = fence(name);
        return new BlockWithItem<>(block, withItem(block));
    }

    public BlockWithItem<FenceBlock, BlockItem> fenceWithItem(String name, BlockBehaviour.Properties properties) {
        DeferredBlock<FenceBlock> block = fence(name, properties);
        return new BlockWithItem<>(block, withItem(block));
    }

    // ============================================================
    // 8. 方块变体 - 栅栏门 (Fence Gate)
    // 1.21构造函数: FenceGateBlock(WoodType, Properties)
    // ============================================================

    /** 栅栏门（使用木类默认属性） */
    public DeferredBlock<FenceGateBlock> fenceGate(String name) {
        return api.getBlocks().register(name,
                () -> new FenceGateBlock(net.minecraft.world.level.block.state.properties.WoodType.OAK, woodLike()));
    }

    /** 自定义栅栏门 */
    public DeferredBlock<FenceGateBlock> fenceGate(String name, BlockBehaviour.Properties properties,
                                                    net.minecraft.world.level.block.state.properties.WoodType woodType) {
        return api.getBlocks().register(name,
                () -> new FenceGateBlock(woodType, properties));
    }

    /** 栅栏门 + 物品 */
    public BlockWithItem<FenceGateBlock, BlockItem> fenceGateWithItem(String name) {
        DeferredBlock<FenceGateBlock> block = fenceGate(name);
        return new BlockWithItem<>(block, withItem(block));
    }

    // ============================================================
    // 9. 方块变体 - 门 (Door)
    // ============================================================

    public DeferredBlock<DoorBlock> door(String name) {
        return door(name, woodLike().noOcclusion(), BlockSetType.OAK);
    }

    public DeferredBlock<DoorBlock> door(String name, BlockBehaviour.Properties properties, BlockSetType blockSetType) {
        return api.getBlocks().register(name,
                () -> new DoorBlock(blockSetType, properties.noOcclusion()));
    }

    /** 铁门（需红石开启） */
    public DeferredBlock<DoorBlock> ironDoor(String name) {
        return door(name, metalLike().noOcclusion(), BlockSetType.IRON);
    }

    /** 门 + 物品 */
    public BlockWithItem<DoorBlock, BlockItem> doorWithItem(String name) {
        DeferredBlock<DoorBlock> block = door(name);
        return new BlockWithItem<>(block, withItem(block));
    }

    /** 铁门 + 物品 */
    public BlockWithItem<DoorBlock, BlockItem> ironDoorWithItem(String name) {
        DeferredBlock<DoorBlock> block = ironDoor(name);
        return new BlockWithItem<>(block, withItem(block));
    }

    // ============================================================
    // 10. 方块变体 - 活板门 (Trapdoor)
    // ============================================================

    public DeferredBlock<TrapDoorBlock> trapdoor(String name) {
        return trapdoor(name, woodLike().noOcclusion(), BlockSetType.OAK);
    }

    public DeferredBlock<TrapDoorBlock> trapdoor(String name, BlockBehaviour.Properties properties, BlockSetType blockSetType) {
        return api.getBlocks().register(name,
                () -> new TrapDoorBlock(blockSetType,
                        properties.noOcclusion().isValidSpawn((s, l, p, t) -> false)));
    }

    /** 铁活板门（需红石开启） */
    public DeferredBlock<TrapDoorBlock> ironTrapdoor(String name) {
        return trapdoor(name, metalLike().noOcclusion(), BlockSetType.IRON);
    }

    /** 活板门 + 物品 */
    public BlockWithItem<TrapDoorBlock, BlockItem> trapdoorWithItem(String name) {
        DeferredBlock<TrapDoorBlock> block = trapdoor(name);
        return new BlockWithItem<>(block, withItem(block));
    }

    /** 铁活板门 + 物品 */
    public BlockWithItem<TrapDoorBlock, BlockItem> ironTrapdoorWithItem(String name) {
        DeferredBlock<TrapDoorBlock> block = ironTrapdoor(name);
        return new BlockWithItem<>(block, withItem(block));
    }

    // ============================================================
    // 11. 方块变体 - 按钮 (Button)
    // ============================================================

    /** 木按钮（可被弹射物触发） */
    public DeferredBlock<ButtonBlock> woodenButton(String name) {
        return api.getBlocks().register(name,
                () -> new ButtonBlock(BlockSetType.OAK, 30,
                        BlockBehaviour.Properties.of()
                                .noCollission().strength(0.5F).pushReaction(PushReaction.DESTROY)));
    }

    /** 石按钮（不能被弹射物触发） */
    public DeferredBlock<ButtonBlock> stoneButton(String name) {
        return api.getBlocks().register(name,
                () -> new ButtonBlock(BlockSetType.STONE, 20,
                        BlockBehaviour.Properties.of()
                                .noCollission().strength(0.5F).pushReaction(PushReaction.DESTROY)));
    }

    // ============================================================
    // 12. 方块变体 - 压力板 (Pressure Plate)
    // 注：1.21中Sensitivity枚举位置有变化，使用DeferredRegister.Blocks时通过基本属性创建
    // ============================================================

    /** 测重压力板（轻质-金：1-15物品对应信号） */
    public DeferredBlock<WeightedPressurePlateBlock> lightWeightedPressurePlate(String name) {
        return api.getBlocks().register(name,
                () -> new WeightedPressurePlateBlock(15, BlockSetType.GOLD,
                        BlockBehaviour.Properties.of().noCollission().strength(0.5F)));
    }

    /** 测重压力板（重质-铁：1-150物品对应信号） */
    public DeferredBlock<WeightedPressurePlateBlock> heavyWeightedPressurePlate(String name) {
        return api.getBlocks().register(name,
                () -> new WeightedPressurePlateBlock(150, BlockSetType.IRON,
                        BlockBehaviour.Properties.of().noCollission().strength(0.5F)));
    }

    /**
     * 普通压力板（通过 Supplier 方式，解决 Sensitivity 版本差异）
     * 用户可自行传入正确的 PressurePlateBlock 实例构造
     */
    public <T extends PressurePlateBlock> DeferredBlock<T> pressurePlate(String name, Supplier<T> supplier) {
        return api.getBlocks().register(name, supplier);
    }

    // ============================================================
    // 13. 玻璃方块
    // 注：1.21中若 GlassBlock 类不可用，则使用普通 Block 并配置为透明无遮挡
    // ============================================================

    /** 普通玻璃（不遮挡视线） */
    public DeferredBlock<Block> glass(String name) {
        return basic(name, glassLike());
    }

    /** 玻璃 + 物品 */
    public BlockWithItem<Block, BlockItem> glassWithItem(String name) {
        DeferredBlock<Block> block = glass(name);
        return new BlockWithItem<>(block, withItem(block));
    }

    /** 玻璃板（平面半透明） */
    public DeferredBlock<IronBarsBlock> glassPane(String name) {
        return api.getBlocks().register(name,
                () -> new IronBarsBlock(glassLike().strength(0.3F)));
    }

    /** 玻璃板 + 物品 */
    public BlockWithItem<IronBarsBlock, BlockItem> glassPaneWithItem(String name) {
        DeferredBlock<IronBarsBlock> block = glassPane(name);
        return new BlockWithItem<>(block, withItem(block));
    }

    // ============================================================
    // 14. 功能方块 - 梯子 (Ladder)
    // ============================================================

    public DeferredBlock<LadderBlock> ladder(String name) {
        return api.getBlocks().register(name,
                () -> new LadderBlock(
                        BlockBehaviour.Properties.of()
                                .strength(0.4F)
                                .sound(SoundType.LADDER)
                                .noOcclusion()
                                .pushReaction(PushReaction.DESTROY)
                ));
    }

    /** 梯子 + 物品 */
    public BlockWithItem<LadderBlock, BlockItem> ladderWithItem(String name) {
        DeferredBlock<LadderBlock> block = ladder(name);
        return new BlockWithItem<>(block, withItem(block));
    }

    // ============================================================
    // 15. 功能方块 - 灯笼 (Lantern)
    // ============================================================

    /** 灯笼（亮度15） */
    public DeferredBlock<LanternBlock> lantern(String name) {
        return lantern(name, 15);
    }

    public DeferredBlock<LanternBlock> lantern(String name, int lightLevel) {
        return api.getBlocks().register(name,
                () -> new LanternBlock(
                        BlockBehaviour.Properties.of()
                                .strength(3.5F)
                                .sound(SoundType.LANTERN)
                                .noOcclusion()
                                .lightLevel(s -> lightLevel)
                                .requiresCorrectToolForDrops()
                                .pushReaction(PushReaction.DESTROY)
                ));
    }

    /** 灵魂灯笼（亮度10） */
    public DeferredBlock<LanternBlock> soulLantern(String name) {
        return lantern(name, 10);
    }

    /** 灯笼 + 物品 */
    public BlockWithItem<LanternBlock, BlockItem> lanternWithItem(String name) {
        DeferredBlock<LanternBlock> block = lantern(name);
        return new BlockWithItem<>(block, withItem(block));
    }

    /** 灵魂灯笼 + 物品 */
    public BlockWithItem<LanternBlock, BlockItem> soulLanternWithItem(String name) {
        DeferredBlock<LanternBlock> block = soulLantern(name);
        return new BlockWithItem<>(block, withItem(block));
    }

    // ============================================================
    // 16. 功能方块 - 工作台 (Crafting Table)
    // ============================================================

    public DeferredBlock<CraftingTableBlock> craftingTable(String name) {
        return api.getBlocks().register(name,
                () -> new CraftingTableBlock(
                        BlockBehaviour.Properties.of()
                                .strength(2.5F)
                                .sound(SoundType.WOOD)
                ));
    }

    /** 工作台 + 物品 */
    public BlockWithItem<CraftingTableBlock, BlockItem> craftingTableWithItem(String name) {
        DeferredBlock<CraftingTableBlock> block = craftingTable(name);
        return new BlockWithItem<>(block, withItem(block));
    }

    // ============================================================
    // 17. 功能方块 - 熔炉 (Furnace / Smoker / Blast Furnace)
    // ============================================================

    /** 熔炉（燃烧时发光） */
    public DeferredBlock<FurnaceBlock> furnace(String name, int litLightLevel) {
        return api.getBlocks().register(name,
                () -> new FurnaceBlock(
                        BlockBehaviour.Properties.of()
                                .strength(3.5F)
                                .sound(SoundType.STONE)
                                .requiresCorrectToolForDrops()
                                .lightLevel(s -> s.getValue(FurnaceBlock.LIT) ? litLightLevel : 0)
                ));
    }

    /** 烟熏炉（食物2倍速） */
    public DeferredBlock<SmokerBlock> smoker(String name) {
        return api.getBlocks().register(name,
                () -> new SmokerBlock(
                        BlockBehaviour.Properties.of()
                                .strength(3.5F)
                                .sound(SoundType.STONE)
                                .requiresCorrectToolForDrops()
                                .lightLevel(s -> s.getValue(SmokerBlock.LIT) ? 13 : 0)
                ));
    }

    /** 高炉（矿物2倍速） */
    public DeferredBlock<BlastFurnaceBlock> blastFurnace(String name) {
        return api.getBlocks().register(name,
                () -> new BlastFurnaceBlock(
                        BlockBehaviour.Properties.of()
                                .strength(3.5F)
                                .sound(SoundType.METAL)
                                .requiresCorrectToolForDrops()
                                .lightLevel(s -> s.getValue(BlastFurnaceBlock.LIT) ? 13 : 0)
                ));
    }

    /** 熔炉 + 物品 */
    public BlockWithItem<FurnaceBlock, BlockItem> furnaceWithItem(String name, int litLightLevel) {
        DeferredBlock<FurnaceBlock> block = furnace(name, litLightLevel);
        return new BlockWithItem<>(block, withItem(block));
    }

    /** 烟熏炉 + 物品 */
    public BlockWithItem<SmokerBlock, BlockItem> smokerWithItem(String name) {
        DeferredBlock<SmokerBlock> block = smoker(name);
        return new BlockWithItem<>(block, withItem(block));
    }

    /** 高炉 + 物品 */
    public BlockWithItem<BlastFurnaceBlock, BlockItem> blastFurnaceWithItem(String name) {
        DeferredBlock<BlastFurnaceBlock> block = blastFurnace(name);
        return new BlockWithItem<>(block, withItem(block));
    }

    // ============================================================
    // 18. 功能方块 - 箱子 (Chest / Barrel)
    // ============================================================

    /** 普通箱子 */
    public DeferredBlock<ChestBlock> chest(String name) {
        return api.getBlocks().register(name,
                () -> new ChestBlock(
                        BlockBehaviour.Properties.of()
                                .strength(2.5F)
                                .sound(SoundType.WOOD),
                        () -> null // ChestBlockEntityType 延迟获取
                ));
    }

    /** 木桶（无需方块实体类型，通用存储） */
    public DeferredBlock<BarrelBlock> barrel(String name) {
        return api.getBlocks().register(name,
                () -> new BarrelBlock(
                        BlockBehaviour.Properties.of()
                                .strength(2.5F)
                                .sound(SoundType.WOOD)
                ));
    }

    /** 木桶 + 物品 */
    public BlockWithItem<BarrelBlock, BlockItem> barrelWithItem(String name) {
        DeferredBlock<BarrelBlock> block = barrel(name);
        return new BlockWithItem<>(block, withItem(block));
    }

    /** 陷阱箱 */
    public DeferredBlock<TrappedChestBlock> trappedChest(String name) {
        return api.getBlocks().register(name,
                () -> new TrappedChestBlock(
                        BlockBehaviour.Properties.of()
                                .strength(2.5F)
                                .sound(SoundType.WOOD)
                ));
    }

    // ============================================================
    // 19. 功能方块 - 铁砧 (Anvil)
    // ============================================================

    public DeferredBlock<AnvilBlock> anvil(String name) {
        return api.getBlocks().register(name,
                () -> new AnvilBlock(
                        BlockBehaviour.Properties.of()
                                .mapColor(MapColor.METAL)
                                .strength(5.0F, 1200.0F)
                                .sound(SoundType.ANVIL)
                                .requiresCorrectToolForDrops()
                ));
    }

    /** 铁砧 + 物品 */
    public BlockWithItem<AnvilBlock, BlockItem> anvilWithItem(String name) {
        DeferredBlock<AnvilBlock> block = anvil(name);
        return new BlockWithItem<>(block, withItem(block));
    }

    // ============================================================
    // 20. 功能方块 - 床 (Bed)
    // ============================================================

    public DeferredBlock<BedBlock> bed(String name) {
        return api.getBlocks().register(name,
                () -> new BedBlock(
                        null, // 颜色：可以通过数据组件设置
                        BlockBehaviour.Properties.of()
                                .strength(0.2F)
                                .sound(SoundType.WOOL)
                                .noOcclusion()
                ));
    }

    // ============================================================
    // 21. 功能方块 - 唱片机 / 音符盒
    // ============================================================

    /** 唱片机（播放音乐唱片） */
    public DeferredBlock<JukeboxBlock> jukebox(String name) {
        return api.getBlocks().register(name,
                () -> new JukeboxBlock(
                        BlockBehaviour.Properties.of()
                                .strength(2.0F)
                                .sound(SoundType.WOOD)
                                .requiresCorrectToolForDrops()
                ));
    }

    /** 音符盒 */
    public DeferredBlock<NoteBlock> noteBlock(String name) {
        return api.getBlocks().register(name,
                () -> new NoteBlock(
                        BlockBehaviour.Properties.of()
                                .strength(0.8F)
                                .sound(SoundType.WOOD)
                                .instrument(NoteBlockInstrument.HARP)
                ));
    }

    /** 唱片机 + 物品 */
    public BlockWithItem<JukeboxBlock, BlockItem> jukeboxWithItem(String name) {
        DeferredBlock<JukeboxBlock> block = jukebox(name);
        return new BlockWithItem<>(block, withItem(block));
    }

    /** 音符盒 + 物品 */
    public BlockWithItem<NoteBlock, BlockItem> noteBlockWithItem(String name) {
        DeferredBlock<NoteBlock> block = noteBlock(name);
        return new BlockWithItem<>(block, withItem(block));
    }

    // ============================================================
    // 22. 铁轨类 (Rail)
    // ============================================================

    /** 普通铁轨 */
    public DeferredBlock<RailBlock> rail(String name) {
        return api.getBlocks().register(name,
                () -> new RailBlock(
                        BlockBehaviour.Properties.of()
                                .strength(0.7F)
                                .sound(SoundType.METAL)
                                .noCollission()
                ));
    }

    /** 充能铁轨 */
    public DeferredBlock<PoweredRailBlock> poweredRail(String name) {
        return api.getBlocks().register(name,
                () -> new PoweredRailBlock(
                        BlockBehaviour.Properties.of()
                                .strength(0.7F)
                                .sound(SoundType.METAL)
                                .noCollission()
                ));
    }

    /** 探测铁轨 */
    public DeferredBlock<DetectorRailBlock> detectorRail(String name) {
        return api.getBlocks().register(name,
                () -> new DetectorRailBlock(
                        BlockBehaviour.Properties.of()
                                .strength(0.7F)
                                .sound(SoundType.METAL)
                                .noCollission()
                ));
    }

    /** 普通铁轨 + 物品 */
    public BlockWithItem<RailBlock, BlockItem> railWithItem(String name) {
        DeferredBlock<RailBlock> block = rail(name);
        return new BlockWithItem<>(block, withItem(block));
    }

    /** 充能铁轨 + 物品 */
    public BlockWithItem<PoweredRailBlock, BlockItem> poweredRailWithItem(String name) {
        DeferredBlock<PoweredRailBlock> block = poweredRail(name);
        return new BlockWithItem<>(block, withItem(block));
    }

    /** 探测铁轨 + 物品 */
    public BlockWithItem<DetectorRailBlock, BlockItem> detectorRailWithItem(String name) {
        DeferredBlock<DetectorRailBlock> block = detectorRail(name);
        return new BlockWithItem<>(block, withItem(block));
    }

    // ============================================================
    // 23. 功能方块 - 黏液块 / 蜂蜜块
    // ============================================================

    /** 黏液块（可反弹） */
    public DeferredBlock<SlimeBlock> slimeBlock(String name) {
        return api.getBlocks().register(name,
                () -> new SlimeBlock(
                        BlockBehaviour.Properties.of()
                                .mapColor(MapColor.GRASS)
                                .strength(0.0F)
                                .sound(SoundType.SLIME_BLOCK)
                                .friction(0.8F)
                                .noOcclusion()
                                .isSuffocating((s, l, p) -> false)
                ));
    }

    /** 蜂蜜块（减速） */
    public DeferredBlock<HoneyBlock> honeyBlock(String name) {
        return api.getBlocks().register(name,
                () -> new HoneyBlock(
                        BlockBehaviour.Properties.of()
                                .mapColor(MapColor.COLOR_ORANGE)
                                .strength(0.0F)
                                .sound(SoundType.HONEY_BLOCK)
                                .speedFactor(0.4F)
                                .jumpFactor(0.5F)
                                .noOcclusion()
                ));
    }

    /** 黏液块 + 物品 */
    public BlockWithItem<SlimeBlock, BlockItem> slimeBlockWithItem(String name) {
        DeferredBlock<SlimeBlock> block = slimeBlock(name);
        return new BlockWithItem<>(block, withItem(block));
    }

    /** 蜂蜜块 + 物品 */
    public BlockWithItem<HoneyBlock, BlockItem> honeyBlockWithItem(String name) {
        DeferredBlock<HoneyBlock> block = honeyBlock(name);
        return new BlockWithItem<>(block, withItem(block));
    }

    // ============================================================
    // 24. 全套方块变体套装（基础+楼梯+台阶+墙）
    // ============================================================

    public FullBlockSet registerFullBlockSet(String name, BlockBehaviour.Properties properties) {
        DeferredBlock<Block> base = basic(name, properties);
        DeferredBlock<StairBlock> stairs = stairs(name + "_stairs", properties,
                () -> base.get().defaultBlockState());
        DeferredBlock<SlabBlock> slab = slab(name + "_slab", properties);
        DeferredBlock<WallBlock> wall = wall(name + "_wall", properties);
        return new FullBlockSet(base, stairs, slab, wall);
    }

    /**
     * 注册全套方块变体 + 对应物品（基础+楼梯+台阶+墙 各自带BlockItem）
     */
    public FullBlockSetWithItems registerFullBlockSetWithItems(String name, BlockBehaviour.Properties properties) {
        DeferredBlock<Block> base = basic(name, properties);
        DeferredBlock<StairBlock> stairs = stairs(name + "_stairs", properties,
                () -> base.get().defaultBlockState());
        DeferredBlock<SlabBlock> slab = slab(name + "_slab", properties);
        DeferredBlock<WallBlock> wall = wall(name + "_wall", properties);
        return new FullBlockSetWithItems(
                base, withItem(base),
                stairs, withItem(stairs),
                slab, withItem(slab),
                wall, withItem(wall)
        );
    }

    public record FullBlockSet(
            DeferredBlock<Block> base,
            DeferredBlock<StairBlock> stairs,
            DeferredBlock<SlabBlock> slab,
            DeferredBlock<WallBlock> wall
    ) {}

    /** 全套方块变体 + 对应物品 */
    public record FullBlockSetWithItems(
            DeferredBlock<Block> base,          DeferredItem<BlockItem> baseItem,
            DeferredBlock<StairBlock> stairs,   DeferredItem<BlockItem> stairsItem,
            DeferredBlock<SlabBlock> slab,      DeferredItem<BlockItem> slabItem,
            DeferredBlock<WallBlock> wall,       DeferredItem<BlockItem> wallItem
    ) {}

    // ============================================================
    // 25. 植物类 - 花 / 树苗 / 草
    // ============================================================

    /** 花类植物（地面上放置） */
    public DeferredBlock<FlowerBlock> flower(String name) {
        return api.getBlocks().register(name,
                () -> new FlowerBlock(
                        null, // 状态效果（可通过 data components 设置或留空）
                        BlockBehaviour.Properties.of()
                                .mapColor(MapColor.PLANT)
                                .strength(0.0F)
                                .noCollission()
                                .sound(SoundType.GRASS)
                                .pushReaction(PushReaction.DESTROY)
                                .isValidSpawn((s, l, p, t) -> false)
                ));
    }

    /** 双格高植物（高草/玫瑰丛等） */
    public DeferredBlock<TallFlowerBlock> tallFlower(String name) {
        return api.getBlocks().register(name,
                () -> new TallFlowerBlock(
                        BlockBehaviour.Properties.of()
                                .mapColor(MapColor.PLANT)
                                .strength(0.0F)
                                .noCollission()
                                .sound(SoundType.GRASS)
                                .pushReaction(PushReaction.DESTROY)
                ));
    }

    /** 花 + 物品 */
    public BlockWithItem<FlowerBlock, BlockItem> flowerWithItem(String name) {
        DeferredBlock<FlowerBlock> block = flower(name);
        return new BlockWithItem<>(block, withItem(block));
    }

    /** 双格高植物 + 物品 */
    public BlockWithItem<TallFlowerBlock, BlockItem> tallFlowerWithItem(String name) {
        DeferredBlock<TallFlowerBlock> block = tallFlower(name);
        return new BlockWithItem<>(block, withItem(block));
    }
}
