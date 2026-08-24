package com.wzw.quick_registration.api;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.placement.CountPlacement;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.structure.templatesystem.TagMatchTest;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * 矿物世界生成构建器（NeoForge 1.21.1）。
 * <p>
 * 两阶段注册：
 * <ol>
 *   <li><b>ConfiguredFeature</b>：定义矿石的目标方块列表 + 矿脉大小</li>
 *   <li><b>PlacedFeature</b>：定义生成频率、高度范围、生物群系</li>
 * </ol>
 * 实际挂到生物群系由 {@link com.wzw.quick_registration.datagen.OreGenProvider} 生成的 BiomeModifier JSON 完成。
 *
 * <pre>{@code
 * OreGenBuilder ore = REG.oreGenBuilder();
 *
 * // 主世界红宝石矿：7个/矿脉，Y=-64~16
 * ore.registerOre("ruby_ore",
 *     ModBlocks.RUBY_ORE, OreGenBuilder.TargetType.OVERWORLD,
 *     7, -64, 16, 4, BiomeTags.IS_OVERWORLD.location());
 *
 * // 深板岩红宝石矿：同上但替换深板岩
 * ore.registerOre("deepslate_ruby_ore",
 *     ModBlocks.DEEPSLATE_RUBY_ORE, OreGenBuilder.TargetType.DEEPSLATE,
 *     4, -64, -16, 3, BiomeTags.IS_OVERWORLD.location());
 *
 * // 下界石英风格：5个/矿脉，Y=10~128
 * ore.registerOre("nether_ruby_ore",
 *     ModBlocks.NETHER_RUBY_ORE, OreGenBuilder.TargetType.NETHER,
 *     5, 10, 128, 8, BiomeTags.IS_NETHER.location());
 * }</pre>
 */
public class OreGenBuilder {
    private final DeferredRegister<ConfiguredFeature<?, ?>> configuredFeatures;
    private final DeferredRegister<PlacedFeature> placedFeatures;
    private final List<OreGenEntry> entries = new ArrayList<>();

    OreGenBuilder(QuickRegistrationAPI api) {
        this.configuredFeatures = DeferredRegister.create(Registries.CONFIGURED_FEATURE, api.getModId());
        this.placedFeatures = DeferredRegister.create(Registries.PLACED_FEATURE, api.getModId());
    }

    /** 注册 DeferredRegister 到事件总线（由 QuickRegistrationAPI.register 统一调用） */
    void register(IEventBus modEventBus) {
        configuredFeatures.register(modEventBus);
        placedFeatures.register(modEventBus);
    }

    /**
     * 注册一个矿石生成。
     *
     * @param name          配方名（同时也是 configured_feature 和 placed_feature 的注册名）
     * @param oreBlock      矿石方块
     * @param targetType    替换目标类型（OVERWORLD / DEEPSLATE / NETHER）
     * @param veinSize      矿脉大小（每个矿脉的方块数）
     * @param minY          最低 Y 高度
     * @param maxY          最高 Y 高度
     * @param countPerChunk 每区块尝试次数（越大越密集）
     * @param biomeTagKey   生物群系标签 ResourceLocation（如 BiomeTags.IS_OVERWORLD.location()）
     */
    public void registerOre(String name,
                             Supplier<Block> oreBlock,
                             TargetType targetType,
                             int veinSize,
                             int minY, int maxY,
                             int countPerChunk,
                             ResourceLocation biomeTagKey) {
        // 1. 确定替换目标（在什么石头中生成）
        BlockState oreState = oreBlock.get().defaultBlockState();
        OreConfiguration.TargetBlockState target = switch (targetType) {
            case OVERWORLD -> OreConfiguration.target(
                    new TagMatchTest(BlockTags.STONE_ORE_REPLACEABLES), oreState);
            case DEEPSLATE -> OreConfiguration.target(
                    new TagMatchTest(BlockTags.DEEPSLATE_ORE_REPLACEABLES), oreState);
            case NETHER -> OreConfiguration.target(
                    new TagMatchTest(BlockTags.BASE_STONE_NETHER), oreState);
        };

        // 2. ConfiguredFeature：OreConfiguration + 矿脉大小
        String cfName = name + "_configured";
        DeferredHolder<ConfiguredFeature<?, ?>, ConfiguredFeature<?, ?>> cfHolder = configuredFeatures.register(
                cfName, () -> new ConfiguredFeature<>(
                        Feature.ORE,
                        new OreConfiguration(List.of(target), veinSize)
                )
        );

        // 3. PlacedFeature：CountPlacement + InSquarePlacement + HeightRange
        String pfName = name + "_placed";
        DeferredHolder<PlacedFeature, PlacedFeature> pfHolder = placedFeatures.register(
                pfName, () -> new PlacedFeature(
                        (Holder<ConfiguredFeature<?, ?>>) (Holder<?>) cfHolder,
                        List.of(
                                CountPlacement.of(countPerChunk),
                                InSquarePlacement.spread(),
                                HeightRangePlacement.uniform(
                                        VerticalAnchor.absolute(minY),
                                        VerticalAnchor.absolute(maxY)
                                )
                        )
                )
        );

        // 4. 记录条目，用于后续生成 BiomeModifier JSON
        entries.add(new OreGenEntry(name, pfName, biomeTagKey));
    }

    /** 矿石生成替换目标类型 */
    public enum TargetType {
        OVERWORLD, DEEPSLATE, NETHER
    }

    /** 获取所有已注册的矿石生成条目（用于 Datagen 生成 BiomeModifier） */
    public List<OreGenEntry> getEntries() { return entries; }

    /** 单条矿石生成记录 */
    public record OreGenEntry(String name, String placedFeatureName, ResourceLocation biomeTag) {}
}
