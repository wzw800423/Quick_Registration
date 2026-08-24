package com.wzw.quick_registration.api;

import com.wzw.quick_registration.api.crafting.CraftingMode;
import com.wzw.quick_registration.api.crafting.QuickCraftingRecipe;
import com.wzw.quick_registration.api.crafting.QuickCraftingRecipeSerializer;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * 自定义合成配方系统元数据持有类
 * <p>
 * 持有一个 {@link RecipeType}、对应的 {@link QuickCraftingRecipeSerializer}、
 * 网格尺寸（rows × cols）、{@link CraftingMode}，以及 COMBINED 模式下的
 * 物品/流体输入槽数量。
 * 由 {@link RecipeTypeBuilder#register()} 创建，一个实例可被多个合成台方块共用。
 *
 * <pre>{@code
 * // 机加工台：物品网格 + 流体组合
 * public static final QuickCraftingRecipeEntry MACHINING = REG.recipeTypeBuilder()
 *     .id("machining_table")
 *     .mode(CraftingMode.COMBINED)
 *     .grid(2, 2)                       // 物品输入: 2x2 = 4 个物品槽
 *     .fluidTanks(1)                     // 可选流体输入: 1 个流体槽 (mb 级)
 *     .register();
 * }</pre>
 */
public class QuickCraftingRecipeEntry {
    private final DeferredHolder<RecipeType<?>, ? extends RecipeType<QuickCraftingRecipe>> recipeType;
    private final DeferredHolder<RecipeSerializer<?>, ? extends QuickCraftingRecipeSerializer> serializer;
    private final int rows;
    private final int cols;
    private final CraftingMode mode;
    /** COMBINED 模式下的流体输入槽数量，通常 1~4；非 COMBINED 模式固定为 0。 */
    private final int fluidTanks;

    public QuickCraftingRecipeEntry(
            DeferredHolder<RecipeType<?>, ? extends RecipeType<QuickCraftingRecipe>> recipeType,
            DeferredHolder<RecipeSerializer<?>, ? extends QuickCraftingRecipeSerializer> serializer,
            int rows, int cols, CraftingMode mode) {
        this(recipeType, serializer, rows, cols, mode, 0);
    }

    public QuickCraftingRecipeEntry(
            DeferredHolder<RecipeType<?>, ? extends RecipeType<QuickCraftingRecipe>> recipeType,
            DeferredHolder<RecipeSerializer<?>, ? extends QuickCraftingRecipeSerializer> serializer,
            int rows, int cols, CraftingMode mode, int fluidTanks) {
        this.recipeType = recipeType;
        this.serializer = serializer;
        this.rows = rows;
        this.cols = cols;
        this.mode = mode;
        this.fluidTanks = fluidTanks;
    }

    public DeferredHolder<RecipeType<?>, ? extends RecipeType<QuickCraftingRecipe>> recipeTypeHolder() {
        return recipeType;
    }

    public DeferredHolder<RecipeSerializer<?>, ? extends QuickCraftingRecipeSerializer> serializerHolder() {
        return serializer;
    }

    /** 实际的 RecipeType（注册完成后可调用） */
    @SuppressWarnings("unchecked")
    public RecipeType<QuickCraftingRecipe> recipeType() {
        return (RecipeType<QuickCraftingRecipe>) recipeType.get();
    }

    /** 实际的 Serializer（注册完成后可调用） */
    @SuppressWarnings("unchecked")
    public QuickCraftingRecipeSerializer serializer() {
        return (QuickCraftingRecipeSerializer) serializer.get();
    }

    public int rows() { return rows; }

    public int cols() { return cols; }

    /** 合成物品输入槽总数 = rows × cols */
    public int slotCount() { return rows * cols; }

    public CraftingMode mode() { return mode; }

    /** 流体输入槽数量（仅 COMBINED 模式有效） */
    public int fluidTanks() { return fluidTanks; }

    /** 是否启用流体输入（COMBINED 且 fluidTanks > 0） */
    public boolean hasFluidInputs() { return mode.isCombined() && fluidTanks > 0; }
}
