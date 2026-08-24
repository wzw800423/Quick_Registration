package com.wzw.quick_registration.datagen;

import com.wzw.quick_registration.api.QuickCraftingRecipeEntry;
import com.wzw.quick_registration.api.OreGenBuilder;
import com.wzw.quick_registration.api.QuickRegistrationAPI;
import net.minecraft.data.DataProvider;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.data.event.GatherDataEvent;

import java.util.function.Consumer;

/**
 * 数据生成协调器（Builder 模式）
 * 一站式注册语言文件等普通 JSON 数据生成器
 * 
 * 注意：本库不生成模型/方块状态文件，模型和材质由模组开发者手动创建
 * 
 * 使用示例：
 * <pre>
 * // 在模组主类构造函数中注册监听器
 * modEventBus.addListener(MyMod::gatherData);
 * 
 * // 然后实现 gatherData 方法
 * public static void gatherData(GatherDataEvent event) {
 *     DataGenHelper.create(event, MOD_ID)
 *         .enLang(lang -> {
 *             lang.item(ModItems.RUBY, "Ruby");
 *             lang.block(ModBlocks.RUBY_BLOCK, "Ruby Block");
 *             lang.creativeTab("ruby_group", "Ruby Mod");
 *         })
 *         .zhCnLang(lang -> {
 *             lang.item(ModItems.RUBY, "红宝石");
 *             lang.block(ModBlocks.RUBY_BLOCK, "红宝石块");
 *             lang.creativeTab("ruby_group", "红宝石模组");
 *         });
 * }
 * </pre>
 */
public class DataGenHelper {
    private final GatherDataEvent event;
    private final String modId;
    private final DataGenerator generator;
    private final PackOutput packOutput;
    private final ExistingFileHelper fileHelper;

    private DataGenHelper(GatherDataEvent event, String modId) {
        this.event = event;
        this.modId = modId;
        this.generator = event.getGenerator();
        this.packOutput = generator.getPackOutput();
        this.fileHelper = event.getExistingFileHelper();
    }

    /**
     * 创建 DataGenHelper 实例
     * @param event GatherDataEvent（在 GatherDataEvent 监听器中获取）
     * @param modId 模组ID
     */
    public static DataGenHelper create(GatherDataEvent event, String modId) {
        return new DataGenHelper(event, modId);
    }

    // ============================================================
    // 语言文件 (Language)
    // ============================================================

    /** 注册英文翻译（en_us） */
    public DataGenHelper enLang(Consumer<QuickLangProvider> config) {
        return lang("en_us", config);
    }

    /** 注册中文翻译（zh_cn） */
    public DataGenHelper zhCnLang(Consumer<QuickLangProvider> config) {
        return lang("zh_cn", config);
    }

    /** 注册中文繁体翻译（zh_tw） */
    public DataGenHelper zhTwLang(Consumer<QuickLangProvider> config) {
        return lang("zh_tw", config);
    }

    /** 注册日语翻译（ja_jp） */
    public DataGenHelper jaLang(Consumer<QuickLangProvider> config) {
        return lang("ja_jp", config);
    }

    /**
     * 注册任意语言的翻译
     * @param locale 语言代码（如 "en_us", "zh_cn", "ja_jp" 等）
     */
    public DataGenHelper lang(String locale, Consumer<QuickLangProvider> config) {
        if (event.includeClient()) {
            event.addProvider(new QuickLangProvider(packOutput, modId, locale, config));
        }
        return this;
    }

    // ============================================================
    // 方块状态 (Block States & Block Models)
    // 生成 blockstates/*.json 和 models/block/*.json
    // 材质 PNG 需手动放在 assets/<modid>/textures/block/
    // ============================================================

    /** 注册方块状态生成器 */
    public DataGenHelper blockStates(Consumer<QuickBlockStateProvider> config) {
        if (event.includeClient()) {
            event.addProvider(new QuickBlockStateProvider(packOutput, modId, fileHelper, config));
        }
        return this;
    }

    // ============================================================
    // 物品模型 (Item Models)
    // 生成 models/item/*.json
    // 材质 PNG 需手动放在 assets/<modid>/textures/item/
    // ============================================================

    /** 注册物品模型生成器 */
    public DataGenHelper itemModels(Consumer<QuickItemModelProvider> config) {
        if (event.includeClient()) {
            event.addProvider(new QuickItemModelProvider(packOutput, modId, fileHelper, config));
        }
        return this;
    }

    // ============================================================
    // 流体模型 (Fluid Models)
    // 生成 blockstates/<name>.json、models/block/<name>.json、models/item/<name>_bucket.json
    // 材质 PNG 需手动放在 assets/<modid>/textures/block/ 和 assets/<modid>/textures/item/
    // ============================================================

    /** 注册流体模型生成器（含流体方块状态、方块模型、桶物品模型） */
    public DataGenHelper fluidModels(Consumer<QuickFluidModelProvider> config) {
        if (event.includeClient()) {
            event.addProvider(new QuickFluidModelProvider(packOutput, modId, fileHelper, config));
        }
        return this;
    }

    // ============================================================
    // 配方 (Recipes)
    // 生成 data/<modid>/recipes/*.json
    // ============================================================

    /** 注册配方生成器 */
    public DataGenHelper recipes(Consumer<QuickRecipeProvider.RecipeContext> config) {
        if (event.includeServer()) {
            event.addProvider(new QuickRecipeProvider(packOutput, event.getLookupProvider(), config));
        }
        return this;
    }

    // ============================================================
    // 自定义合成配方 (Custom Recipes)
    // 生成 data/<modid>/recipes/*.json（自定义合成台配方）
    // ============================================================

    /**
     * 注册自定义合成配方生成器
     * <p>
     * 为指定的 {@link QuickCraftingRecipeEntry} 生成 shaped / shapeless / slot_based 配方 JSON。
     * 一个 entry 对应一个 Provider 实例。
     *
     * @param recipe 配方类型 entry（由 RecipeTypeBuilder.register() 创建）
     * @param config 配方配置（使用 {@link CustomRecipeBuilder} 流式 API）
     *
     * <pre>{@code
     * DataGenHelper.create(event, MOD_ID)
     *     .customRecipes(MACHINING, builder -> {
     *         builder.shaped("steel_block", ModItems.STEEL_BLOCK.get())
     *             .pattern("SSS").pattern("SSS").pattern("SSS")
     *             .define('S', ModItems.STEEL_INGOT.get())
     *             .save();
     *
     *         builder.shapeless("magazine", ModItems.MAGAZINE.get())
     *             .requires(ModItems.STEEL_PLATE.get())
     *             .requires(ModTags.STEEL_PLATES)
     *             .save();
     *     });
     * }</pre>
     */
    public DataGenHelper customRecipes(QuickCraftingRecipeEntry recipe, Consumer<CustomRecipeBuilder> config) {
        if (event.includeServer()) {
            event.addProvider(new CustomRecipeProvider(packOutput, event.getLookupProvider(), recipe, config));
        }
        return this;
    }

    // ============================================================
    // 矿物世界生成 (Ore Generation)
    // 生成 data/<modid>/neoforge/biome_modifier/*.json
    // ConfiguredFeature / PlacedFeature 由 OreGenBuilder 在运行时 DeferredRegister 注册
    // ============================================================

    /**
     * 注册矿物世界生成 BiomeModifier 生成器。
     * <p>
     * 使用前需先通过 {@link QuickRegistrationAPI#oreGenBuilder()} 注册矿石：
     * <pre>{@code
     * // 在模组构造函数中（register 之前）
     * OreGenBuilder ore = REG.oreGenBuilder();
     * ore.registerOre("ruby_ore", ModBlocks.RUBY_ORE,
     *     OreGenBuilder.TargetType.OVERWORLD,
     *     7, -64, 16, 4, BiomeTags.IS_OVERWORLD.location());
     * }</pre>
     * 然后在 gatherData 中调用本方法生成 BiomeModifier JSON。
     *
     * @param api           QuickRegistrationAPI 实例（用于获取已注册的 OreGenBuilder）
     * @param config         额外的矿石注册回调（可选，通常在 Mod 构造函数中已完成）
     */
    public DataGenHelper oreGen(QuickRegistrationAPI api, Consumer<OreGenBuilder> config) {
        OreGenBuilder oreGenBuilder = api.oreGenBuilder();
        config.accept(oreGenBuilder);
        if (event.includeServer()) {
            event.addProvider(new OreGenProvider(packOutput, modId, oreGenBuilder));
        }
        return this;
    }

    /**
     * 注册矿物世界生成（无额外回调，适用于在 Mod 构造函数中已注册完毕的情况）。
     */
    public DataGenHelper oreGen(QuickRegistrationAPI api) {
        return oreGen(api, builder -> {});
    }

    // ============================================================
    // 获取器（供自定义 Provider 使用）
    // ============================================================

    public DataGenerator getGenerator() {
        return generator;
    }

    public PackOutput getPackOutput() {
        return packOutput;
    }

    public ExistingFileHelper getFileHelper() {
        return fileHelper;
    }

    public boolean includeClient() {
        return event.includeClient();
    }

    public boolean includeServer() {
        return event.includeServer();
    }

    /**
     * 注册自定义 DataProvider
     * @param provider 数据提供者
     * @param clientSide 是否为客户端数据（true=客户端，false=服务端）
     */
    public <T extends DataProvider> DataGenHelper custom(T provider, boolean clientSide) {
        if ((clientSide && event.includeClient()) || (!clientSide && event.includeServer())) {
            event.addProvider(provider);
        }
        return this;
    }
}
