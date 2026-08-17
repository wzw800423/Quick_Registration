package com.wzw.quick_registration.datagen;

import com.wzw.quick_registration.api.QuickCraftingRecipeEntry;
import com.wzw.quick_registration.api.crafting.QuickCraftingRecipeSerializer;
import com.wzw.quick_registration.api.crafting.QuickShapedCraftingRecipe;
import net.minecraft.core.NonNullList;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 自定义合成台 - 有序合成配方构建器
 * <p>
 * 流式 API：通过 pattern + define 构造有序合成配方 JSON 并输出到 {@link RecipeOutput}。
 * 生成的 JSON 结构：
 * <pre>{@code
 * {
 *   "type": "<modid>:<recipe_type>",
 *   "recipe_format": "shaped",
 *   "group": "",
 *   "pattern": ["SSS", "S S", "SSS"],
 *   "key": {"S": {"item": "mymod:steel_ingot"}},
 *   "result": {"id": "mymod:receiver", "count": 1}
 * }
 * }</pre>
 */
public class CustomShapedBuilder {
    /** 关联的配方类型 entry（提供 type id、serializer 等） */
    private final QuickCraftingRecipeEntry recipeEntry;
    /** 配方输出 */
    private final RecipeOutput output;
    /** 配方文件名（如 "ruby_sword" 或 "mymod:ruby_sword"） */
    private final String name;
    /** 结果物品 */
    private final ItemLike result;
    /** 产出数量 */
    private final int count;
    /** pattern 行列表 */
    private final List<String> patterns = new ArrayList<>();
    /** key 字符到成分的映射（使用 LinkedHashMap 保持插入顺序） */
    private final Map<Character, Ingredient> keys = new LinkedHashMap<>();
    /** 配方分组（配方书中同组合并显示） */
    private String group = "";

    CustomShapedBuilder(QuickCraftingRecipeEntry recipeEntry, RecipeOutput output,
                        String name, ItemLike result, int count) {
        this.recipeEntry = recipeEntry;
        this.output = output;
        this.name = name;
        this.result = result;
        this.count = count;
    }

    /** 添加一行 pattern */
    public CustomShapedBuilder pattern(String pattern) {
        this.patterns.add(pattern);
        return this;
    }

    /** 定义 key 对应的物品 */
    public CustomShapedBuilder define(char key, ItemLike item) {
        this.keys.put(key, Ingredient.of(item));
        return this;
    }

    /** 定义 key 对应的标签 */
    public CustomShapedBuilder define(char key, TagKey<Item> tag) {
        this.keys.put(key, Ingredient.of(tag));
        return this;
    }

    /** 定义 key 对应的成分 */
    public CustomShapedBuilder define(char key, Ingredient ingredient) {
        this.keys.put(key, ingredient);
        return this;
    }

    /** 设置配方分组 */
    public CustomShapedBuilder group(String group) {
        this.group = group;
        return this;
    }

    /** 解锁条件：玩家获得某物品（本库简化实现，不写入 JSON） */
    public CustomShapedBuilder unlockedBy(String name, ItemLike item) {
        return this;
    }

    /** 解锁条件：玩家获得某标签下的物品（本库简化实现，不写入 JSON） */
    public CustomShapedBuilder unlockedBy(String name, TagKey<Item> tag) {
        return this;
    }

    /** 构建配方对象并输出到 RecipeOutput（JSON 由 Serializer codec 自动序列化） */
    public void save() {
        if (patterns.isEmpty()) {
            throw new IllegalStateException("pattern 不能为空: " + name);
        }

        ResourceLocation id = ResourceLocation.parse(name);
        ItemStack resultStack = new ItemStack(result, count);

        // 构建有序合成成分列表（width × height 行优先排列，空格用 Ingredient.EMPTY 占位）
        int width = patterns.get(0).length();
        int height = patterns.size();
        NonNullList<Ingredient> ingredients = NonNullList.withSize(width * height, Ingredient.EMPTY);
        for (int row = 0; row < height; row++) {
            String rowStr = patterns.get(row);
            if (rowStr.length() != width) {
                throw new IllegalStateException("pattern 每行宽度必须一致: " + name);
            }
            for (int col = 0; col < width; col++) {
                char ch = rowStr.charAt(col);
                if (ch != ' ') {
                    Ingredient ing = keys.get(ch);
                    if (ing == null) {
                        throw new IllegalStateException("pattern 引用了未定义的符号: '" + ch + "' in " + name);
                    }
                    ingredients.set(col + row * width, ing);
                }
            }
        }

        // 构建配方对象（RecipeOutput 会通过 Serializer 的 codec 自动序列化为 JSON，含 type 字段）
        QuickCraftingRecipeSerializer serializer = recipeEntry.serializer();
        QuickShapedCraftingRecipe recipe = new QuickShapedCraftingRecipe(
                serializer, id, resultStack, group, width, height, ingredients, true);

        // 输出配方（advancement 传 null 表示不生成解锁条件）
        output.accept(id, recipe, null);
    }
}
