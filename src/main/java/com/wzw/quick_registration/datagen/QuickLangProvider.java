package com.wzw.quick_registration.datagen;

import net.minecraft.data.PackOutput;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.common.data.LanguageProvider;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.function.Consumer;

/**
 * 快速语言文件生成器
 * 支持通过 Consumer 配置翻译，无需创建子类
 * 
 * 使用示例：
 * <pre>
 * DataGenHelper.create(event, "mymod")
 *     .enLang(lang -> {
 *         lang.item(ModItems.RUBY, "Ruby");
 *         lang.block(ModBlocks.RUBY_BLOCK, "Ruby Block");
 *         lang.creativeTab("ruby_group", "Ruby Mod");
 *     })
 *     .zhCnLang(lang -> {
 *         lang.item(ModItems.RUBY, "红宝石");
 *         lang.block(ModBlocks.RUBY_BLOCK, "红宝石块");
 *     });
 * </pre>
 */
public class QuickLangProvider extends LanguageProvider {
    private final Consumer<QuickLangProvider> config;

    public QuickLangProvider(PackOutput output, String modId, String locale, Consumer<QuickLangProvider> config) {
        super(output, modId, locale);
        this.config = config;
    }

    @Override
    protected void addTranslations() {
        config.accept(this);
    }

    // ============================================================
    // 便捷方法 - 支持DeferredItem/DeferredBlock
    // ============================================================

    /** 添加物品翻译（自动生成 key: item.modid.itemname） */
    public void item(DeferredItem<?> item, String name) {
        add("item." + item.getId().toLanguageKey(), name);
    }

    /** 添加方块翻译（自动生成 key: block.modid.blockname） */
    public void block(DeferredBlock<?> block, String name) {
        add("block." + block.getId().toLanguageKey(), name);
    }

    /**
     * 添加流体翻译（自动生成 key: block.modid.fluidname）
     * <p>注意：流体翻译 key 与 block 同前缀，因为流体方块在创造栏里以 block 形式显示。
     * @param fluid 流体 Holder（通常是 FluidBuilder.register() 返回的 source/flowing）
     */
    public void fluid(DeferredHolder<Fluid, ?> fluid, String name) {
        add("block." + fluid.getId().toLanguageKey(), name);
    }

    /**
     * 添加流体桶翻译（自动生成 key: item.modid.fluidname_bucket）
     * @param bucket 流体桶 DeferredItem
     */
    public void fluidBucket(DeferredItem<?> bucket, String name) {
        add("item." + bucket.getId().toLanguageKey(), name);
    }

    /**
     * 添加 FluidType 描述翻译（自动生成 key: fluid_type.modid.fluidname）
     * <p>用于在 FluidType.descriptionId() 中显示的流体类型名（如 JEI 显示）。
     * @param fluidType 流体类型 Holder
     */
    public void fluidType(DeferredHolder<FluidType, ?> fluidType, String name) {
        add("fluid_type." + fluidType.getId().toLanguageKey(), name);
    }

    /** 添加创造模式标签页标题 */
    public void creativeTab(String tabKey, String name) {
        add("itemGroup." + tabKey, name);
    }

    /** 添加工具提示翻译 */
    public void tooltip(String key, String name) {
        add("tooltip." + key, name);
    }

    /** 添加进度（成就）标题和描述 */
    public void advancement(String key, String title, String description) {
        add("advancements." + key + ".title", title);
        add("advancements." + key + ".description", description);
    }

    /** 添加死亡消息翻译 */
    public void death(String key, String message) {
        add("death.attack." + key, message);
    }

    /** 添加字幕翻译 */
    public void subtitle(String key, String subtitle) {
        add("subtitles." + key, subtitle);
    }

    /** 添加生物翻译 */
    public void entityType(String key, String name) {
        add("entity." + key, name);
    }

    /** 添加附魔翻译 */
    public void enchantment(String key, String name) {
        add("enchantment." + key, name);
    }

    /** 添加效果翻译 */
    public void effect(String key, String name) {
        add("effect." + key, name);
    }
}
