package com.wzw.quick_registration.datagen;

import com.google.gson.JsonObject;
import com.wzw.quick_registration.api.FluidBuilder;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * 快速流体模型生成器
 *
 * <p>生成流体相关的客户端资源：
 * <ul>
 *   <li>{@code blockstates/<name>.json} - 流体方块状态</li>
 *   <li>{@code models/block/<name>.json} - 流体方块模型（parent: neoforge:fluid，引用流体纹理）</li>
 *   <li>{@code models/item/<name>_bucket.json} - 流体桶物品模型（parent: item/generated，引用桶纹理）</li>
 * </ul>
 *
 * <p>材质 PNG 需手动放在：
 * <ul>
 *   <li>{@code assets/<modid>/textures/block/<name>.png} - 流体静止/流动纹理</li>
 *   <li>{@code assets/<modid>/textures/item/<name>_bucket.png} - 桶物品纹理（可选，缺省回退到 minecraft:water_bucket）</li>
 * </ul>
 *
 * <p>使用示例：
 * <pre>
 * DataGenHelper.create(event, MOD_ID)
 *     .fluidModels(fluids -> {
 *         fluids.register(ModFluids.RUBY_FLUID);                       // 全自动：name 与 FluidEntry.name 一致
 *         fluids.register(ModFluids.RUBY_FLUID, "ruby_fluid_still");    // 指定静止纹理名
 *     });
 * </pre>
 *
 * <p>说明：NeoForge 21.1.x 的流体方块模型使用 {@code neoforge:fluid} 作为父模型，
 * 该模型由 NeoForge 提供的 {@code ForgeFluidModel} 渲染器解释，
 * 通过 {@code fluid} 纹理字段引用 {@code block/<textureName>.png}。
 */
public class QuickFluidModelProvider implements DataProvider {
    private final PackOutput output;
    private final String modId;
    private final ExistingFileHelper fileHelper;
    private final List<FluidModelEntry> entries = new ArrayList<>();

    public QuickFluidModelProvider(PackOutput output, String modId, ExistingFileHelper fileHelper,
                                    Consumer<QuickFluidModelProvider> config) {
        this.output = output;
        this.modId = modId;
        this.fileHelper = fileHelper;
        config.accept(this);
    }

    // ============================================================
    // 注册 API
    // ============================================================

    /**
     * 注册流体资源（使用 FluidEntry 中的 name 作为纹理名）
     * @param fluidEntry FluidBuilder.register() 返回的 FluidEntry
     */
    public void register(FluidBuilder.FluidEntry fluidEntry) {
        // 从 source holder 的 ResourceLocation 中取 path 作为 name 和默认纹理名
        String name = fluidEntry.source().getId().getPath();
        register(fluidEntry, name);
    }

    /**
     * 注册流体资源，指定静止纹理名
     * @param fluidEntry FluidBuilder.register() 返回的 FluidEntry
     * @param stillTextureName 静止纹理文件名（不含扩展名，引用 textures/block/<stillTextureName>.png）
     */
    public void register(FluidBuilder.FluidEntry fluidEntry, String stillTextureName) {
        String name = fluidEntry.source().getId().getPath();
        ResourceLocation blockId = fluidEntry.block().getId();
        ResourceLocation bucketId = fluidEntry.bucket().getId();
        entries.add(new FluidModelEntry(name, blockId, bucketId, stillTextureName));
    }

    // ============================================================
    // DataProvider
    // ============================================================

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> futures = new ArrayList<>();
        for (FluidModelEntry entry : entries) {
            // 1. blockstates/<name>.json
            futures.add(writeBlockState(cache, entry));
            // 2. models/block/<name>.json
            futures.add(writeBlockModel(cache, entry));
            // 3. models/item/<name>_bucket.json
            futures.add(writeBucketModel(cache, entry));
        }
        return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]));
    }

    @Override
    public String getName() {
        return "Quick Fluid Models: " + modId;
    }

    // ============================================================
    // JSON 生成
    // ============================================================

    /**
     * 生成 blockstates/<name>.json：
     * <pre>
     * {
     *   "variants": {
     *     "": { "model": "<modid>:block/<name>" }
     *   }
     * }
     * </pre>
     * LiquidBlock 永远使用空 variant（流体方块无 BlockState 属性变化）
     */
    private CompletableFuture<?> writeBlockState(CachedOutput cache, FluidModelEntry entry) {
        JsonObject root = new JsonObject();
        JsonObject variants = new JsonObject();
        JsonObject model = new JsonObject();
        model.addProperty("model", modId + ":block/" + entry.name);
        variants.add("", model);
        root.add("variants", variants);

        return DataProvider.saveStable(cache, root,
                output.getOutputFolder(PackOutput.Target.RESOURCE_PACK)
                        .resolve(modId).resolve("blockstates").resolve(entry.name + ".json"));
    }

    /**
     * 生成 models/block/<name>.json：
     * <pre>
     * {
     *   "parent": "neoforge:fluid",
     *   "textures": { "fluid": "<modid>:block/<textureName>" }
     * }
     * </pre>
     * NeoForge 的 neoforge:fluid 父模型通过 fluid 纹理字段渲染整个方块表面（六面同纹）。
     */
    private CompletableFuture<?> writeBlockModel(CachedOutput cache, FluidModelEntry entry) {
        JsonObject root = new JsonObject();
        root.addProperty("parent", "neoforge:fluid");
        JsonObject textures = new JsonObject();
        textures.addProperty("fluid", modId + ":block/" + entry.textureName);
        root.add("textures", textures);

        return DataProvider.saveStable(cache, root,
                output.getOutputFolder(PackOutput.Target.RESOURCE_PACK)
                        .resolve(modId).resolve("models").resolve("block").resolve(entry.name + ".json"));
    }

    /**
     * 生成 models/item/<name>_bucket.json：
     * <pre>
     * {
     *   "parent": "item/generated",
     *   "textures": { "layer0": "<modid>:item/<name>_bucket" }
     * }
     * </pre>
     * 若用户未提供 bucket 纹理，可手动引用其他路径，本方法默认使用 <name>_bucket。
     */
    private CompletableFuture<?> writeBucketModel(CachedOutput cache, FluidModelEntry entry) {
        JsonObject root = new JsonObject();
        root.addProperty("parent", "item/generated");
        JsonObject textures = new JsonObject();
        // 桶物品纹理名按惯例与流体同前缀 + "_bucket"
        textures.addProperty("layer0", modId + ":item/" + entry.name + "_bucket");
        root.add("textures", textures);

        return DataProvider.saveStable(cache, root,
                output.getOutputFolder(PackOutput.Target.RESOURCE_PACK)
                        .resolve(modId).resolve("models").resolve("item").resolve(entry.name + "_bucket.json"));
    }

    // ============================================================
    // 数据载体
    // ============================================================

    private record FluidModelEntry(
            String name,
            ResourceLocation blockId,
            ResourceLocation bucketId,
            String textureName
    ) {}
}
