package com.wzw.quick_registration.datagen;

import com.wzw.quick_registration.api.QuickCraftingRecipeEntry;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;

import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * 自定义合成配方数据生成器
 * <p>
 * 继承 {@link RecipeProvider}，在 {@link #buildRecipes(RecipeOutput)} 中构造
 * {@link CustomRecipeBuilder} 并调用用户配置，实现自定义合成配方的 JSON 生成。
 * <p>
 * 一个 {@link CustomRecipeProvider} 实例对应一个 {@link QuickCraftingRecipeEntry}，
 * 即一个 RecipeType 下的所有配方。
 */
public class CustomRecipeProvider extends RecipeProvider {
    /** 关联的配方类型 entry */
    private final QuickCraftingRecipeEntry recipeEntry;
    /** 用户配方配置（通过 CustomRecipeBuilder 流式 API 定义配方） */
    private final Consumer<CustomRecipeBuilder> config;

    public CustomRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries,
                                QuickCraftingRecipeEntry recipeEntry, Consumer<CustomRecipeBuilder> config) {
        super(output, registries);
        this.recipeEntry = recipeEntry;
        this.config = config;
    }

    @Override
    protected void buildRecipes(RecipeOutput output) {
        CustomRecipeBuilder builder = new CustomRecipeBuilder(recipeEntry, output);
        config.accept(builder);
    }
}
