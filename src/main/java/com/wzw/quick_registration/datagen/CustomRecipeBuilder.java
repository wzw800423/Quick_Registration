package com.wzw.quick_registration.datagen;

import com.wzw.quick_registration.api.QuickCraftingRecipeEntry;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.world.level.ItemLike;

/**
 * 自定义合成配方构建器入口
 * <p>
 * 每个 {@link CustomRecipeBuilder} 绑定一个 {@link QuickCraftingRecipeEntry}（含 RecipeType + 网格信息 + CraftingMode），
 * 通过 {@link #shaped} / {@link #shapeless} / {@link #slot} 方法创建子构建器，最终通过子构建器的 {@code save()} 输出 JSON。
 * <p>
 * 使用示例：
 * <pre>{@code
 * DataGenHelper.create(event, MOD_ID)
 *     .customRecipes(MACHINING, builder -> {
 *         builder.shaped("steel_block", ModItems.STEEL_BLOCK.get())
 *             .pattern("SSS")
 *             .pattern("SSS")
 *             .pattern("SSS")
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
public class CustomRecipeBuilder {
    /** 关联的配方类型 entry */
    private final QuickCraftingRecipeEntry recipe;
    /** 配方输出（由 CustomRecipeProvider.buildRecipes 传入） */
    private final RecipeOutput output;

    public CustomRecipeBuilder(QuickCraftingRecipeEntry recipe, RecipeOutput output) {
        this.recipe = recipe;
        this.output = output;
    }

    // ============================================================
    // 有序合成（Shaped）
    // ============================================================

    /** 有序合成（产出数量 1） */
    public CustomShapedBuilder shaped(String name, ItemLike result) {
        return shaped(name, result, 1);
    }

    /** 有序合成（指定产出数量） */
    public CustomShapedBuilder shaped(String name, ItemLike result, int count) {
        validateShaped();
        return new CustomShapedBuilder(recipe, output, name, result, count);
    }

    // ============================================================
    // 无序合成（Shapeless）
    // ============================================================

    /** 无序合成（产出数量 1） */
    public CustomShapelessBuilder shapeless(String name, ItemLike result) {
        return shapeless(name, result, 1);
    }

    /** 无序合成（指定产出数量） */
    public CustomShapelessBuilder shapeless(String name, ItemLike result, int count) {
        validateShapeless();
        return new CustomShapelessBuilder(recipe, output, name, result, count);
    }

    // ============================================================
    // 命名槽位合成（Slot Based）
    // ============================================================

    /** 命名槽位合成（产出数量 1） */
    public CustomSlotBuilder slot(String name, ItemLike result) {
        return slot(name, result, 1);
    }

    /** 命名槽位合成（指定产出数量） */
    public CustomSlotBuilder slot(String name, ItemLike result, int count) {
        validateSlot();
        return new CustomSlotBuilder(recipe, output, name, result, count);
    }

    // ============================================================
    // 组合配方（物品 + 流体 → 物品）
    // ============================================================

    /** 组合配方（产出数量 1） */
    public CustomCombinedBuilder combined(String name, ItemLike result) {
        return combined(name, result, 1);
    }

    /** 组合配方（指定产出数量） */
    public CustomCombinedBuilder combined(String name, ItemLike result, int count) {
        validateCombined();
        return new CustomCombinedBuilder(recipe, output, name, result, count);
    }

    // ============================================================
    // 模式验证
    // ============================================================

    /** 验证当前配方类型是否支持 shaped 模式 */
    private void validateShaped() {
        if (!recipe.mode().supportsShaped()) {
            throw new IllegalStateException(
                    "配方类型 " + recipe.recipeTypeHolder().getId() + " 不支持 shaped 模式（当前模式: " + recipe.mode() + "）");
        }
    }

    /** 验证当前配方类型是否支持 shapeless 模式 */
    private void validateShapeless() {
        if (!recipe.mode().supportsShapeless()) {
            throw new IllegalStateException(
                    "配方类型 " + recipe.recipeTypeHolder().getId() + " 不支持 shapeless 模式（当前模式: " + recipe.mode() + "）");
        }
    }

    /** 验证当前配方类型是否为 slot_based 模式 */
    private void validateSlot() {
        if (!recipe.mode().isSlotBased()) {
            throw new IllegalStateException(
                    "配方类型 " + recipe.recipeTypeHolder().getId() + " 不支持 slot_based 模式（当前模式: " + recipe.mode() + "）");
        }
    }

    /** 验证当前配方类型是否为 combined 模式 */
    private void validateCombined() {
        if (!recipe.mode().isCombined()) {
            throw new IllegalStateException(
                    "配方类型 " + recipe.recipeTypeHolder().getId() + " 不支持 combined 模式（当前模式: " + recipe.mode() + "）");
        }
    }
}
