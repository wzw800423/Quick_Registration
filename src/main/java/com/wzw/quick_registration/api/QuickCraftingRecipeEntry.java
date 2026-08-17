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
 * 网格尺寸（rows × cols）和 {@link CraftingMode}。
 * 由 {@link RecipeTypeBuilder#register()} 创建，一个实例可被多个合成台方块共用。
 *
 * <pre>{@code
 * public static final QuickCraftingRecipeEntry MACHINING = REG.recipeTypeBuilder()
 *     .id("machining_table")
 *     .grid(3, 2)
 *     .mode(CraftingMode.BOTH)
 *     .register();
 * }</pre>
 */
public class QuickCraftingRecipeEntry {
    private final DeferredHolder<RecipeType<?>, ? extends RecipeType<QuickCraftingRecipe>> recipeType;
    private final DeferredHolder<RecipeSerializer<?>, ? extends QuickCraftingRecipeSerializer> serializer;
    private final int rows;
    private final int cols;
    private final CraftingMode mode;

    public QuickCraftingRecipeEntry(
            DeferredHolder<RecipeType<?>, ? extends RecipeType<QuickCraftingRecipe>> recipeType,
            DeferredHolder<RecipeSerializer<?>, ? extends QuickCraftingRecipeSerializer> serializer,
            int rows, int cols, CraftingMode mode) {
        this.recipeType = recipeType;
        this.serializer = serializer;
        this.rows = rows;
        this.cols = cols;
        this.mode = mode;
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

    /** 合成槽总数 = rows × cols */
    public int slotCount() { return rows * cols; }

    public CraftingMode mode() { return mode; }
}
