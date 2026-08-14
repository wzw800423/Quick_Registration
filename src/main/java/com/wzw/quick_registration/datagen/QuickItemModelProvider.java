package com.wzw.quick_registration.datagen;

import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.function.Consumer;

/**
 * 快速物品模型生成器
 * 生成 models/item/*.json
 * 
 * 材质（PNG）需要手动放在 assets/<modid>/textures/item/ 下
 * 本生成器会自动引用 textures/item/<name>.png 作为材质路径
 * 
 * 使用示例：
 * <pre>
 * DataGenHelper.create(event, MOD_ID)
 *     .itemModels(models -> {
 *         models.basicItem(ModItems.RUBY);              // 普通物品（generated）
 *         models.handheld(ModItems.RUBY_SWORD);          // 工具（handheld）
 *         models.spawnEgg(ModItems.ZOMBIE_SPAWN_EGG);    // 刷怪蛋
 *         models.blockItem(ModItems.RUBY_BLOCK_ITEM);    // 方块物品
 *     });
 * </pre>
 */
public class QuickItemModelProvider extends ItemModelProvider {
    private final Consumer<QuickItemModelProvider> config;

    public QuickItemModelProvider(PackOutput output, String modId, ExistingFileHelper fileHelper,
                                   Consumer<QuickItemModelProvider> config) {
        super(output, modId, fileHelper);
        this.config = config;
    }

    @Override
    protected void registerModels() {
        config.accept(this);
    }

    // ============================================================
    // 基础物品模型
    // ============================================================

    /** 普通物品（parent: item/generated，纹理: item/<name>.png） */
    public void basicItem(DeferredItem<?> item) {
        basicItem(item.get());
    }

    /**
     * 普通物品，指定纹理名
     * @param textureName 纹理文件名（引用 textures/item/<textureName>.png）
     */
    public void basicItem(DeferredItem<?> item, String textureName) {
        withExistingParent(item.getId().getPath(), "item/generated")
                .texture("layer0", modLoc("item/" + textureName));
    }

    /**
     * 手持物品模型（工具/武器，parent: item/handheld）
     * 纹理路径: item/<name>.png
     */
    public void handheld(DeferredItem<?> item) {
        withExistingParent(item.getId().getPath(), "item/handheld")
                .texture("layer0", modLoc("item/" + item.getId().getPath()));
    }

    /**
     * 手持物品模型，指定纹理名
     * @param textureName 纹理文件名（引用 textures/item/<textureName>.png）
     */
    public void handheld(DeferredItem<?> item, String textureName) {
        withExistingParent(item.getId().getPath(), "item/handheld")
                .texture("layer0", modLoc("item/" + textureName));
    }

    // ============================================================
    // 特殊物品模型
    // ============================================================

    /** 刷怪蛋模型（parent: item/template_spawn_egg） */
    public void spawnEgg(DeferredItem<?> item) {
        withExistingParent(item.getId().getPath(), "item/template_spawn_egg");
    }

    /** 盾牌模型（parent: item/handheld + blocking overlay） */
    public void shield(DeferredItem<?> item) {
        withExistingParent(item.getId().getPath(), "item/handheld")
                .texture("layer0", modLoc("item/" + item.getId().getPath()));
    }

    /**
     * 自定义 generated 模型（指定纹理路径）
     * @param texturePath 完整纹理路径（如 "mymod:item/ruby"）
     */
    public void generated(DeferredItem<?> item, String texturePath) {
        withExistingParent(item.getId().getPath(), "item/generated")
                .texture("layer0", texturePath);
    }

    // ============================================================
    // 方块物品模型
    // ============================================================

    /**
     * 方块物品模型（parent 为 block 模型）
     * @param blockModelName 方块模型名称（如 "ruby_block"）
     */
    public void blockItem(String blockModelName) {
        withExistingParent(blockModelName, modLoc("block/" + blockModelName));
    }

    /**
     * 方块物品模型（自动从 DeferredItem 获取名称）
     */
    public void blockItem(DeferredItem<?> blockItem) {
        String name = blockItem.getId().getPath();
        withExistingParent(name, modLoc("block/" + name));
    }

    // ============================================================
    // 自定义引用已存在模型
    // ============================================================

    /**
     * 引用已存在的自定义模型文件（不生成新模型，仅引用）
     * @param modelPath 模型路径（如 "item/my_custom_model"）
     */
    public void customModel(DeferredItem<?> item, String modelPath) {
        withExistingParent(item.getId().getPath(), modLoc(modelPath));
    }

    /**
     * 使用指定父模型
     * @param parent 父模型路径（如 "item/handheld" 或 "minecraft:item/generated"）
     */
    public void withParent(DeferredItem<?> item, String parent) {
        withExistingParent(item.getId().getPath(), parent);
    }

    /**
     * 使用指定父模型和纹理
     */
    public void withParent(DeferredItem<?> item, String parent, String texturePath) {
        withExistingParent(item.getId().getPath(), parent)
                .texture("layer0", texturePath);
    }
}
