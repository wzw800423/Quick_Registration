package com.wzw.quick_registration.api.crafting;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * 无序合成配方
 * <p>
 * 检查输入容器中非空物品数量是否等于成分数量，再用 "复制成分列表 + 逐一匹配" 的
 * 任意顺序匹配算法进行校验（贪心：每个物品匹配第一个可用的成分并移除）。
 */
public class QuickShapelessCraftingRecipe extends QuickCraftingRecipe {
    /** 所需成分列表（任意顺序） */
    private final NonNullList<Ingredient> ingredients;
    /** 创建此配方的 serializer（用于 getSerializer / getType） */
    private final QuickCraftingRecipeSerializer serializer;

    public QuickShapelessCraftingRecipe(QuickCraftingRecipeSerializer serializer,
                                        ResourceLocation id, ItemStack result, String group,
                                        NonNullList<Ingredient> ingredients) {
        super(id, result, group);
        this.serializer = serializer;
        this.ingredients = ingredients;
    }

    public NonNullList<Ingredient> getIngredientList() {
        return ingredients;
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return this.ingredients;
    }

    @Override
    public net.minecraft.world.item.crafting.RecipeSerializer<?> getSerializer() {
        return serializer;
    }

    @Override
    public net.minecraft.world.item.crafting.RecipeType<?> getType() {
        return serializer.getRecipeType();
    }

    @Override
    public boolean matches(RecipeInput input, Level level) {
        // 第一遍：统计非空槽位数（不收集到 List，避免分配）
        int nonEmpty = 0;
        for (int i = 0; i < input.size(); i++) {
            if (!input.getItem(i).isEmpty()) nonEmpty++;
        }
        // 非空格数量必须与成分数量一致
        if (nonEmpty != ingredients.size()) return false;

        // 使用 boolean[] 标记已消费的成分（替代 ArrayList 复制，零装箱零扩容）
        // ingredients 通常 ≤9（合成网格尺寸），boolean[] 创建开销极小
        int ingSize = ingredients.size();
        boolean[] used = new boolean[ingSize];
        int consumed = 0;
        for (int i = 0; i < input.size() && consumed < ingSize; i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) continue;
            boolean found = false;
            for (int j = 0; j < ingSize; j++) {
                if (!used[j] && ingredients.get(j).test(stack)) {
                    used[j] = true;
                    consumed++;
                    found = true;
                    break;
                }
            }
            if (!found) return false;
        }
        return consumed == ingSize;
    }

    /**
     * 从 JSON 解析无序合成配方
     *
     * @param serializer 所属 serializer（用于 getSerializer / getType）
     * @param id         配方 id
     * @param group      配方分组
     * @param result     结果物品
     * @param json       完整配方 JSON（包含 ingredients 数组）
     * @param registries 注册表访问
     */
    public static QuickShapelessCraftingRecipe fromJson(QuickCraftingRecipeSerializer serializer,
                                                        ResourceLocation id, String group, ItemStack result,
                                                        JsonObject json, HolderLookup.Provider registries) {
        RegistryOps<JsonElement> ops = RegistryOps.create(com.mojang.serialization.JsonOps.INSTANCE, registries);
        return fromJson(serializer, id, group, result, json, ops);
    }

    /** 使用已构造的 {@link RegistryOps} 解析（供 Serializer 编解码内部使用） */
    static QuickShapelessCraftingRecipe fromJson(QuickCraftingRecipeSerializer serializer,
                                                 ResourceLocation id, String group, ItemStack result,
                                                 JsonObject json, RegistryOps<JsonElement> ops) {
        JsonArray arr = GsonHelper.getAsJsonArray(json, "ingredients");
        NonNullList<Ingredient> ingredients = NonNullList.create();
        for (JsonElement e : arr) {
            ingredients.add(getOrThrow(Ingredient.CODEC_NONEMPTY.parse(ops, e), "ingredients"));
        }
        if (ingredients.isEmpty()) {
            throw new IllegalStateException("ingredients 不能为空");
        }
        return new QuickShapelessCraftingRecipe(serializer, id, result, group, ingredients);
    }
}
