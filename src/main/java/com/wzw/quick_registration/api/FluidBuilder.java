package com.wzw.quick_registration.api;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Consumer;

/**
 * 流体快速构建器（适配 Minecraft 1.21.1 + NeoForge 21.1.x）
 *
 * <p>一次注册会同时创建：
 * <ul>
 *   <li>{@link FluidType}（流体属性：密度、粘度、温度、光照等）</li>
 *   <li>静止源流体（Source，如 minecraft:water）</li>
 *   <li>流动态流体（Flowing，如 minecraft:flowing_water）</li>
 *   <li>{@link LiquidBlock}（流体方块）</li>
 *   <li>{@link BucketItem}（流体桶）</li>
 * </ul>
 *
 * <p>注意：1.21.1 的 {@link FlowingFluid} 已不再提供 {@code Source}/{@code Flowing} 内部类，
 * 本构建器通过实现 {@link FlowingFluid} 的抽象方法来区分静止与流动两种状态。
 *
 * <p>使用示例：
 * <pre>
 * public static final FluidBuilder.FluidEntry RUBY_FLUID = REG.fluidBuilder()
 *     .name("ruby_fluid")
 *     .properties(p -> p
 *         .descriptionId("block.mymod.ruby_fluid")
 *         .density(1500)
 *         .viscosity(2000)
 *         .temperature(400)
 *         .lightLevel(6)
 *         .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL_LAVA)
 *         .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY_LAVA)
 *     )
 *     .infinite(false)
 *     .slopeFindDistance(3)
 *     .dropOff(1)
 *     .tickRate(10)
 *     .register();
 *
 * FluidType type    = RUBY_FLUID.fluidType().get();
 * FlowingFluid src  = RUBY_FLUID.source().get();
 * FlowingFluid flow = RUBY_FLUID.flowing().get();
 * LiquidBlock block  = RUBY_FLUID.block().get();
 * BucketItem bucket  = RUBY_FLUID.bucket().get();
 * </pre>
 */
public class FluidBuilder {

    private final QuickRegistrationAPI api;
    private final DeferredRegister<Fluid> fluids;
    private final DeferredRegister<FluidType> fluidTypes;
    private final DeferredRegister.Blocks blocks;
    private final DeferredRegister.Items items;

    // ---- 构建状态 ----
    private String name;
    private Consumer<FluidType.Properties> propsConsumer = p -> {};
    private boolean infinite = false;   // 默认不可无限再生（类似岩浆）
    private int slopeFindDistance = 4;   // 默认像水
    private int dropOff = 1;
    private int tickRate = 5;            // 水=5
    private BlockBehaviour.Properties blockProps = BlockBehaviour.Properties.of()
            .replaceable()
            .noCollission()
            .strength(100.0F)
            .noLootTable();
    private Item.Properties bucketProps = new Item.Properties()
            .craftRemainder(Items.BUCKET)
            .stacksTo(1);

    public FluidBuilder(QuickRegistrationAPI api) {
        this.api = api;
        this.fluids = api.getFluids();
        this.fluidTypes = api.getFluidTypes();
        this.blocks = api.getBlocks();
        this.items = api.getItems();
    }

    // ============================================================
    // 配置方法
    // ============================================================

    /**
     * 流体基础名（必填）
     * 注册结果：
     *   fluidType = {@code <name>}           /  block = {@code <name>}
     *   source    = {@code <name>}           /  bucket = {@code <name>_bucket}
     *   flowing   = {@code flowing_<name>}
     */
    public FluidBuilder name(String name) {
        this.name = name;
        return this;
    }

    /** 配置 FluidType 物理属性 */
    public FluidBuilder properties(Consumer<FluidType.Properties> consumer) {
        this.propsConsumer = consumer;
        return this;
    }

    /** 是否像水一样无限生成（默认 false，像岩浆一样不可再生） */
    public FluidBuilder infinite(boolean infinite) {
        this.infinite = infinite;
        return this;
    }

    /** 流体流动寻路距离（水=4，岩浆=2） */
    public FluidBuilder slopeFindDistance(int dist) {
        this.slopeFindDistance = dist;
        return this;
    }

    /** 流体每层的高度衰减（水=1，岩浆在下界=2） */
    public FluidBuilder dropOff(int dropOff) {
        this.dropOff = dropOff;
        return this;
    }

    /** 相邻块流动更新延迟（ticks，水=5，岩浆=30） */
    public FluidBuilder tickRate(int tickRate) {
        this.tickRate = tickRate;
        return this;
    }

    /** 像水一样的预设：可无限、低密度、快速流动 */
    public FluidBuilder waterLike() {
        return properties(p -> p
                        .descriptionId("block.minecraft.water")
                        .density(1000)
                        .viscosity(1000)
                        .temperature(300)
                        .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                        .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY))
                .infinite(true)
                .slopeFindDistance(4)
                .dropOff(1)
                .tickRate(5);
    }

    /** 像岩浆一样的预设：不可再生、高密度、缓慢流动、发光 */
    public FluidBuilder lavaLike() {
        return properties(p -> p
                        .descriptionId("block.minecraft.lava")
                        .density(3000)
                        .viscosity(6000)
                        .temperature(1300)
                        .lightLevel(15)
                        .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL_LAVA)
                        .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY_LAVA))
                .infinite(false)
                .slopeFindDistance(2)
                .dropOff(2)
                .tickRate(30);
    }

    /** 自定义流体方块属性 */
    public FluidBuilder blockProperties(BlockBehaviour.Properties props) {
        this.blockProps = props;
        return this;
    }

    /** 自定义桶物品属性 */
    public FluidBuilder bucketProperties(Item.Properties props) {
        this.bucketProps = props;
        return this;
    }

    // ============================================================
    // 注册
    // ============================================================

    /**
     * 执行注册，返回一个包含所有对象的 {@link FluidEntry}
     */
    public FluidEntry register() {
        if (name == null) throw new IllegalStateException("FluidBuilder.name() must be called before register()");

        // ─── 1. 注册 FluidType ───
        DeferredHolder<FluidType, FluidType> fluidType = fluidTypes.register(name, () -> {
            FluidType.Properties props = FluidType.Properties.create();
            // 默认值（与水/岩浆桶声效一致）
            props.sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL);
            props.sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY);
            // 用户自定义覆盖
            propsConsumer.accept(props);
            return new FluidType(props);
        });

        // ─── 2. 准备：使用 AtomicReference 解决 source/flowing/bucket 之间的循环引用 ───
        final java.util.concurrent.atomic.AtomicReference<DeferredHolder<Fluid, FlowingFluid>> sourceRef
                = new java.util.concurrent.atomic.AtomicReference<>();
        final java.util.concurrent.atomic.AtomicReference<DeferredHolder<Fluid, FlowingFluid>> flowingRef
                = new java.util.concurrent.atomic.AtomicReference<>();
        final java.util.concurrent.atomic.AtomicReference<DeferredItem<BucketItem>> bucketRef
                = new java.util.concurrent.atomic.AtomicReference<>();

        // ─── 3. 注册 静止源流体 (Source) ───
        // isSource = true，固定 amount = 8，不注册 LEVEL 属性
        DeferredHolder<Fluid, FlowingFluid> source = fluids.register(name, () -> new QuickFlowingFluid(
                fluidType, sourceRef, flowingRef, bucketRef,
                infinite, slopeFindDistance, dropOff, tickRate
        ) {
            @Override
            protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> builder) {
                // Source 仅注册 FALLING（是否有向下的水流），不注册 LEVEL
                super.createFluidStateDefinition(builder);
            }

            @Override
            public int getAmount(FluidState state) {
                return 8;
            }

            @Override
            public boolean isSource(FluidState state) {
                return true;
            }
        });

        // ─── 4. 注册 流动态流体 (Flowing) ───
        // isSource = false，amount 由 LEVEL 属性决定（1-7）
        DeferredHolder<Fluid, FlowingFluid> flowing = fluids.register("flowing_" + name, () -> new QuickFlowingFluid(
                fluidType, sourceRef, flowingRef, bucketRef,
                infinite, slopeFindDistance, dropOff, tickRate
        ) {
            @Override
            protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> builder) {
                // Flowing 注册 LEVEL 属性（1-7）
                super.createFluidStateDefinition(builder);
                builder.add(LEVEL);
            }

            @Override
            public int getAmount(FluidState state) {
                return state.getValue(LEVEL);
            }

            @Override
            public boolean isSource(FluidState state) {
                return false;
            }
        });

        sourceRef.set(source);
        flowingRef.set(flowing);

        // ─── 5. 注册 流体方块 ───
        DeferredBlock<LiquidBlock> block = blocks.register(name,
                () -> new LiquidBlock(source.get(), blockProps));

        // ─── 6. 注册 桶物品 ───
        DeferredItem<BucketItem> bucket = items.register(name + "_bucket",
                () -> new BucketItem(source.get(), bucketProps));

        bucketRef.set(bucket);

        return new FluidEntry(fluidType, source, flowing, block, bucket);
    }

    // ============================================================
    // 抽象基类：共享 FlowingFluid 抽象方法实现
    // ============================================================

    /**
     * 共享基类：所有静止/流动流体共享的 FlowingFluid 抽象方法实现。
     * 子类只需重写 {@link #getAmount(FluidState)} 和 {@link #isSource(FluidState)} 即可区分两种状态。
     */
    private static abstract class QuickFlowingFluid extends FlowingFluid {
        private final DeferredHolder<FluidType, FluidType> fluidType;
        private final java.util.concurrent.atomic.AtomicReference<DeferredHolder<Fluid, FlowingFluid>> sourceRef;
        private final java.util.concurrent.atomic.AtomicReference<DeferredHolder<Fluid, FlowingFluid>> flowingRef;
        private final java.util.concurrent.atomic.AtomicReference<DeferredItem<BucketItem>> bucketRef;
        private final boolean infinite;
        private final int slopeFindDistance;
        private final int dropOff;
        private final int tickRate;

        QuickFlowingFluid(DeferredHolder<FluidType, FluidType> fluidType,
                          java.util.concurrent.atomic.AtomicReference<DeferredHolder<Fluid, FlowingFluid>> sourceRef,
                          java.util.concurrent.atomic.AtomicReference<DeferredHolder<Fluid, FlowingFluid>> flowingRef,
                          java.util.concurrent.atomic.AtomicReference<DeferredItem<BucketItem>> bucketRef,
                          boolean infinite,
                          int slopeFindDistance,
                          int dropOff,
                          int tickRate) {
            this.fluidType = fluidType;
            this.sourceRef = sourceRef;
            this.flowingRef = flowingRef;
            this.bucketRef = bucketRef;
            this.infinite = infinite;
            this.slopeFindDistance = slopeFindDistance;
            this.dropOff = dropOff;
            this.tickRate = tickRate;
        }

        @Override
        public FluidType getFluidType() {
            return fluidType.get();
        }

        @Override
        public FlowingFluid getFlowing() {
            return flowingRef.get().get();
        }

        @Override
        public FlowingFluid getSource() {
            return sourceRef.get().get();
        }

        @Override
        public Item getBucket() {
            return bucketRef.get().get();
        }

        @Override
        protected boolean canConvertToSource(Level level) {
            return infinite;
        }

        @Override
        protected void beforeDestroyingBlock(LevelAccessor level, BlockPos pos, BlockState state) {
            // 与水/岩浆一致：方块被流体淹没前不做特殊处理
        }

        @Override
        protected int getSlopeFindDistance(LevelReader reader) {
            return slopeFindDistance;
        }

        @Override
        protected int getDropOff(LevelReader reader) {
            return dropOff;
        }

        @Override
        public int getTickDelay(LevelReader reader) {
            return tickRate;
        }

        @Override
        protected boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, Fluid fluidIn, Direction direction) {
            // 默认像水一样：仅当方向为向下且非同类流体时可被替换
            return direction == Direction.DOWN && !this.isSame(fluidIn);
        }

        @Override
        protected float getExplosionResistance() {
            return 100.0F;
        }

        @Override
        protected BlockState createLegacyBlock(FluidState state) {
            // 不注册 LiquidBlock 时返回 AIR（实际本构建器总是注册 LiquidBlock，由 BucketItem 使用）
            return net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        }

        @Override
        protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> builder) {
            // 默认仅注册 FALLING 属性（向下水流标志），子类 Flowing 会再追加 LEVEL
            builder.add(FALLING);
        }
    }

    // ============================================================
    // 注册结果
    // ============================================================

    /**
     * 流体注册结果，包含：
     * <ul>
     *   <li>{@code fluidType}: FluidType 物理属性</li>
     *   <li>{@code source}:    静止源流体</li>
     *   <li>{@code flowing}:   流动态流体</li>
     *   <li>{@code block}:     流体方块（世界里占格子的方块）</li>
     *   <li>{@code bucket}:    对应桶物品</li>
     * </ul>
     */
    public record FluidEntry(
            DeferredHolder<FluidType, FluidType> fluidType,
            DeferredHolder<Fluid, FlowingFluid> source,
            DeferredHolder<Fluid, FlowingFluid> flowing,
            DeferredBlock<LiquidBlock> block,
            DeferredItem<BucketItem> bucket
    ) {}
}
