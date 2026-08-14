package com.wzw.quick_registration.datagen;

import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.*;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.registries.DeferredBlock;

import java.util.function.Consumer;

/**
 * 快速方块状态生成器
 * 生成 blockstates/*.json 和 models/block/*.json
 * 
 * 材质（PNG）需要手动放在 assets/<modid>/textures/block/ 下
 * 本生成器会自动引用 textures/block/<name>.png 作为材质路径
 * 
 * 使用示例：
 * <pre>
 * DataGenHelper.create(event, MOD_ID)
 *     .blockStates(states -> {
 *         states.simpleBlockWithItem(ModBlocks.RUBY_BLOCK);
 *         states.cubeColumn(ModBlocks.RUBY_PILLAR, "ruby_pillar_top", "ruby_pillar_side");
 *         states.fullBlockSet(ModBlocks.RUBY_SET, "ruby_block");
 *     });
 * </pre>
 */
public class QuickBlockStateProvider extends BlockStateProvider {
    private final Consumer<QuickBlockStateProvider> config;

    public QuickBlockStateProvider(PackOutput output, String modId, ExistingFileHelper fileHelper,
                                    Consumer<QuickBlockStateProvider> config) {
        super(output, modId, fileHelper);
        this.config = config;
    }

    @Override
    protected void registerStatesAndModels() {
        config.accept(this);
    }

    // ============================================================
    // 普通方块（六面同纹理）
    // ============================================================

    /** 简单方块（自动生成 cubeAll 模型 + blockstate + 物品模型） */
    public void simpleBlockWithItem(DeferredBlock<?> block) {
        simpleBlockWithItem(block, block.getId().getPath());
    }

    /**
     * 简单方块，指定纹理名称
     * @param textureName 纹理文件名（不含扩展名，引用 textures/block/<textureName>.png）
     */
    public void simpleBlockWithItem(DeferredBlock<?> block, String textureName) {
        ModelFile model = models().cubeAll(block.getId().getPath(), texture(textureName));
        simpleBlock(block.get(), model);
        simpleBlockItem(block.get(), model);
    }

    // ============================================================
    // 六面不同纹理的方块
    // ============================================================

    /**
     * cube 模型（上/下/北/南/东/西 各自纹理）
     * @param block 方块
     * @param down  底面纹理名
     * @param up    顶面纹理名
     * @param north 北面纹理名
     * @param south 南面纹理名
     * @param east  东面纹理名
     * @param west  西面纹理名
     */
    public void cubeWithItem(DeferredBlock<?> block,
                              String down, String up,
                              String north, String south,
                              String east, String west) {
        ModelFile model = models().cube(block.getId().getPath(),
                        texture(down), texture(up),
                        texture(north), texture(south),
                        texture(east), texture(west));
        simpleBlock(block.get(), model);
        simpleBlockItem(block.get(), model);
    }

    /**
     * column 模型（顶/底同纹理 + 侧面同纹理，如原木/柱子）
     * @param block 方块
     * @param end   顶底面纹理名
     * @param side  侧面纹理名
     */
    public void cubeColumnWithItem(DeferredBlock<?> block, String end, String side) {
        ModelFile model = models().cubeColumn(block.getId().getPath(), texture(end), texture(side));
        simpleBlock(block.get(), model);
        simpleBlockItem(block.get(), model);
    }

    // ============================================================
    // 台阶 / 楼梯 / 墙
    // ============================================================

    /** 台阶（使用同一纹理） */
    public void slabWithItem(DeferredBlock<SlabBlock> block, String textureName) {
        slabBlock(block.get(), texture(textureName), texture(textureName));
        simpleBlockItem(block.get(), models().cubeAll(block.getId().getPath(), texture(textureName)));
    }

    /** 楼梯 */
    public void stairsWithItem(DeferredBlock<StairBlock> block, String textureName) {
        stairsBlock(block.get(), texture(textureName));
    }

    /** 墙 */
    public void wallWithItem(DeferredBlock<WallBlock> block, String textureName) {
        wallBlock(block.get(), texture(textureName));
    }

    // ============================================================
    // 栅栏 / 栅栏门
    // ============================================================

    /** 栅栏 */
    public void fenceWithItem(DeferredBlock<FenceBlock> block, String textureName) {
        fenceBlock(block.get(), texture(textureName));
    }

    /** 栅栏门 */
    public void fenceGateWithItem(DeferredBlock<FenceGateBlock> block, String textureName) {
        fenceGateBlock(block.get(), texture(textureName));
    }

    // ============================================================
    // 门 / 活板门
    // ============================================================

    /** 门（需要上下半纹理） */
    public void doorWithItem(DeferredBlock<DoorBlock> block, String bottomTexture, String topTexture) {
        doorBlock(block.get(), texture(bottomTexture), texture(topTexture));
    }

    /** 活板门 */
    public void trapdoorWithItem(DeferredBlock<TrapDoorBlock> block, String textureName, boolean orientable) {
        trapdoorBlock(block.get(), texture(textureName), orientable);
    }

    // ============================================================
    // 玻璃 / 玻璃板
    // ============================================================

    /** 玻璃板（面板纹理 + 边缘纹理） */
    public void glassPaneWithItem(DeferredBlock<IronBarsBlock> block, String paneTexture, String edgeTexture) {
        paneBlock(block.get(), texture(paneTexture), texture(edgeTexture));
    }

    // ============================================================
    // 全套方块变体
    // ============================================================

    /**
     * 一次性生成全套方块变体的模型（基础+楼梯+台阶+墙）
     * @param block 基础方块
     * @param textureName 基础纹理名
     */
    public void fullBlockSet(DeferredBlock<?> block, String textureName) {
        simpleBlockWithItem(block, textureName);
    }

    /**
     * 一次性生成全套方块变体
     * @param base    基础方块
     * @param stairs  楼梯方块
     * @param slab    台阶方块
     * @param wall    墙方块
     * @param textureName 纹理名
     */
    public void fullBlockSet(DeferredBlock<?> base,
                              DeferredBlock<StairBlock> stairs,
                              DeferredBlock<SlabBlock> slab,
                              DeferredBlock<WallBlock> wall,
                              String textureName) {
        simpleBlockWithItem(base, textureName);
        stairsWithItem(stairs, textureName);
        slabWithItem(slab, textureName);
        wallWithItem(wall, textureName);
    }

    // ============================================================
    // 辅助方法
    // ============================================================

    /**
     * 获取纹理路径（自动拼接 modid:block/name）
     * @param textureName 纹理文件名（不含扩展名）
     */
    public ResourceLocation texture(String textureName) {
        return modLoc("block/" + textureName);
    }

    /**
     * 使用自定义已存在的模型文件（不生成新模型，仅引用）
     * @param modelPath 模型路径（如 "block/my_custom_model"）
     */
    public void customModel(DeferredBlock<?> block, String modelPath) {
        ModelFile model = models().getExistingFile(modLoc(modelPath));
        simpleBlock(block.get(), model);
    }

    /**
     * 使用自定义已存在的模型文件 + 自动生成物品模型
     */
    public void customModelWithItem(DeferredBlock<?> block, String modelPath) {
        ModelFile model = models().getExistingFile(modLoc(modelPath));
        simpleBlock(block.get(), model);
        simpleBlockItem(block.get(), model);
    }
}
