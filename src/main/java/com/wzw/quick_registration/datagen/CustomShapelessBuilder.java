package com.wzw.quick_registration.datagen;

import com.wzw.quick_registration.api.QuickCraftingRecipeEntry;
import com.wzw.quick_registration.api.crafting.QuickCraftingRecipeSerializer;
import com.wzw.quick_registration.api.crafting.QuickShapelessCraftingRecipe;
import net.minecraft.core.NonNullList;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;

import java.util.ArrayList;
import java.util.List;

/**
 * 自定义合成台 - 无序合成配方构建器
 * <p>
 * 流式 API：通过 requires 添加成分，构造无序合成配方 JSON 并输出到 {@link RecipeOutput}。
 * 生成的 JSON 结构：
 * <pre>{@code
 * {
 *   "type": "<modid>:<recipe_type>",
 *   "recipe_format": "shapeless",
 *   "group": "",
 *   "ingredients": [{"item": "mymod:steel_plate"}, {"tag": "c:plates/steel"}],
 *   "result": {"id": "mymod:magazine", "count": 1}
 * }
 * }</pre>
 */
public class CustomShapelessBuilder {
    /** 关联的配方类型 entry（提供 type id、serializer 等） */
    private final QuickCraftingRecipeEntry recipeEntry;
    /** 配方输出 */
    private final RecipeOutput output;
    /** 配方文件名 */
    private final String name;
    /** 结果物品 */
    private final ItemLike result;
    /** 产出数量 */
    private final int count;
    /** 所需成分列表（任意顺序匹配） */
    private final List<Ingredient> ingredients = new ArrayList<>();
    /** 配方分组 */
    private String group = "";

    CustomShapelessBuilder(QuickCraftingRecipeEntry recipeEntry, RecipeOutput output,
                           String name, ItemLike result, int count) {
        this.recipeEntry = recipeEntry;
        this.output = output;
        this.name = name;
        this.result = result;
        this.count = count;
    }

    /** 添加所需物品成分 */
    public CustomShapelessBuilder requires(ItemLike item) {
        this.ingredients.add(Ingredient.of(item));
        return this;
    }

    /** 添加所需物品成分（指定数量，等价于多次添加） */
    public CustomShapelessBuilder requires(ItemLike item, int count) {
        for (int i = 0; i < count; i++) {
            this.ingredients.add(Ingredient.of(item));
        }
        return this;
    }

    /** 添加所需标签成分 */
    public CustomShapelessBuilder requires(TagKey<Item> tag) {
        this.ingredients.add(Ingredient.of(tag));
        return this;
    }

    /** 添加所需成分 */
    public CustomShapelessBuilder requires(Ingredient ingredient) {
        this.ingredients.add(ingredient);
        return this;
    }

    /** 设置配方分组 */
    public CustomShapelessBuilder group(String group) {
        this.group = group;
        return this;
    }

    /** 解锁条件：玩家获得某物品（本库简化实现，不写入 JSON） */
    public CustomShapelessBuilder unlockedBy(String name, ItemLike item) {
        return this;
    }

    /** 解锁条件：玩家获得某标签下的物品（本库简化实现，不写入 JSON） */
    public CustomShapelessBuilder unlockedBy(String name, TagKey<Item> tag) {
        return this;
    }

    /** 构建配方对象并输出到 RecipeOutput（JSON 由 Serializer codec 自动序列化） */
    public void save() {
        if (ingredients.isEmpty()) {
            throw new IllegalStateException("ingredients 不能为空: " + name);
        }

        ResourceLocation id = ResourceLocation.parse(name);
        ItemStack resultStack = new ItemStack(result, count);

        // 构建配方对象（RecipeOutput 会通过 Serializer 的 codec 自动序列化为 JSON，含 type 字段）
        QuickCraftingRecipeSerializer serializer = recipeEntry.serializer();
        NonNullList<Ingredient> ingredientList = NonNullList.create();
        ingredientList.addAll(ingredients);
        QuickShapelessCraftingRecipe recipe = new QuickShapelessCraftingRecipe(
                serializer, id, resultStack, group, ingredientList);

        // 输出配方（advancement 传 null 表示不生成解锁条件）
        output.accept(id, recipe, null);
    }
}
