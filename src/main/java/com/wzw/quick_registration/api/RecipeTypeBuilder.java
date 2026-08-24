package com.wzw.quick_registration.api;

import com.wzw.quick_registration.api.crafting.CraftingMode;
import com.wzw.quick_registration.api.crafting.QuickCraftingRecipe;
import com.wzw.quick_registration.api.crafting.QuickCraftingRecipeSerializer;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * 自定义配方系统构建器
 * <p>
 * 注册一个 {@link RecipeType} + 对应的 {@link QuickCraftingRecipeSerializer}，
 * 并指定网格尺寸、匹配模式、以及 COMBINED 模式下的流体输入槽数量。
 * <p>
 * 一个 RecipeType 可被多个合成台方块共用（如铁/金工作台共用一套配方）。
 *
 * <pre>{@code
 * // 传统网格配方
 * public static final QuickCraftingRecipeEntry MACHINING = REG.recipeTypeBuilder()
 *     .id("machining_table")
 *     .grid(3, 2)                       // 3 列 × 2 行 = 6 槽
 *     .mode(CraftingMode.BOTH)          // shaped + shapeless
 *     .register();
 *
 * // MEK 风格物品+流体组合配方
 * public static final QuickCraftingRecipeEntry INFUSING = REG.recipeTypeBuilder()
 *     .id("infusing_table")
 *     .mode(CraftingMode.COMBINED)      // MEK 风格: 物品 + 流体 → 物品
 *     .grid(2, 1)                       // 物品输入: 2 槽 (N×M 网格，shapeless 式匹配)
 *     .fluidTanks(1)                     // 流体输入: 1 槽 (mb 级)
 *     .register();
 * }</pre>
 */
public class RecipeTypeBuilder {
    private final QuickRegistrationAPI api;
    private String id;
    private int rows = 3;
    private int cols = 3;
    private CraftingMode mode = CraftingMode.BOTH;
    private int fluidTanks = 0;

    public RecipeTypeBuilder(QuickRegistrationAPI api) {
        this.api = api;
    }

    /** 必填：配方类型 id，type 字段值为 &lt;modid&gt;:&lt;id&gt; */
    public RecipeTypeBuilder id(String id) {
        this.id = id;
        return this;
    }

    /** 必填：网格行列数（例如 3×3、2×2、5×1） */
    public RecipeTypeBuilder grid(int rows, int cols) {
        this.rows = rows;
        this.cols = cols;
        return this;
    }

    /** 可选：匹配模式，默认 BOTH */
    public RecipeTypeBuilder mode(CraftingMode mode) {
        this.mode = mode;
        return this;
    }

    /**
     * 可选：MEK 风格 COMBINED 模式下的流体输入槽数量（建议 1~4，默认 0）。
     * 仅在 mode == COMBINED 时生效；其他模式会被强制为 0。
     */
    public RecipeTypeBuilder fluidTanks(int fluidTanks) {
        this.fluidTanks = Math.max(0, fluidTanks);
        return this;
    }

    /**
     * 注册 RecipeType 和 Serializer，返回元数据 holder。
     * <p>
     * RecipeType 使用一个简单的实现：把 matches 委托给配方本身的 matches 方法，
     * 这样查找配方时只需遍历该 type 下所有配方并调用其 matches。
     */
    public QuickCraftingRecipeEntry register() {
        if (id == null || id.isEmpty()) {
            throw new IllegalStateException("RecipeTypeBuilder.id() 必须指定非空 id");
        }
        if (rows <= 0 || cols <= 0) {
            throw new IllegalStateException("RecipeTypeBuilder.grid() 行列数必须 > 0");
        }
        int actualFluidTanks = mode.isCombined() ? fluidTanks : 0;

        // 创建 RecipeType：1.21.1 中为简单标记接口，配方查找由 RecipeManager 遍历调用 recipe.matches() 完成
        RecipeType<QuickCraftingRecipe> type = new RecipeType<>() {};

        // 注册 RecipeType
        DeferredHolder<RecipeType<?>, RecipeType<QuickCraftingRecipe>> typeHolder =
                api.getRecipeTypes().register(id, () -> type);

        // 注册 Serializer（Serializer 构造需要 RecipeType 实例）
        DeferredHolder<RecipeSerializer<?>, QuickCraftingRecipeSerializer> serializerHolder =
                api.getRecipeSerializers().register(id, () -> new QuickCraftingRecipeSerializer(type));

        return new QuickCraftingRecipeEntry(typeHolder, serializerHolder, rows, cols, mode, actualFluidTanks);
    }
}
