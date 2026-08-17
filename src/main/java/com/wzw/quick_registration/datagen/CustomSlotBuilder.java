package com.wzw.quick_registration.datagen;

import com.wzw.quick_registration.api.QuickCraftingRecipeEntry;
import com.wzw.quick_registration.api.crafting.QuickCraftingRecipeSerializer;
import com.wzw.quick_registration.api.crafting.QuickSlotCraftingRecipe;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 自定义合成台 - 命名槽位合成配方构建器
 * <p>
 * 流式 API：通过 slot / emptySlot 声明每个槽位的要求，构造 slot_based 配方 JSON 并输出到 {@link RecipeOutput}。
 * 生成的 JSON 结构：
 * <pre>{@code
 * {
 *   "type": "<modid>:<recipe_type>",
 *   "recipe_format": "slot_based",
 *   "group": "",
 *   "slots": [
 *     {"slot": 0, "item": "mymod:receiver"},
 *     {"slot": 1, "tag": "mymod:barrels"}
 *   ],
 *   "result": {"id": "mymod:ak47", "count": 1}
 * }
 * }</pre>
 * <p>
 * 未在 slots 中声明的槽位默认要求为空。
 */
public class CustomSlotBuilder {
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
    /** 槽位声明列表 */
    private final List<QuickSlotCraftingRecipe.SlotIngredient> slots = new ArrayList<>();
    /** 配方分组 */
    private String group = "";

    CustomSlotBuilder(QuickCraftingRecipeEntry recipeEntry, RecipeOutput output,
                      String name, ItemLike result, int count) {
        this.recipeEntry = recipeEntry;
        this.output = output;
        this.name = name;
        this.result = result;
        this.count = count;
    }

    /** 声明指定槽位必须为某物品 */
    public CustomSlotBuilder slot(int index, ItemLike item) {
        this.slots.add(new QuickSlotCraftingRecipe.SlotIngredient(index, Optional.of(Ingredient.of(item))));
        return this;
    }

    /** 声明指定槽位必须为某标签下的物品 */
    public CustomSlotBuilder slot(int index, TagKey<Item> tag) {
        this.slots.add(new QuickSlotCraftingRecipe.SlotIngredient(index, Optional.of(Ingredient.of(tag))));
        return this;
    }

    /** 声明指定槽位必须匹配某成分 */
    public CustomSlotBuilder slot(int index, Ingredient ingredient) {
        this.slots.add(new QuickSlotCraftingRecipe.SlotIngredient(index, Optional.of(ingredient)));
        return this;
    }

    /** 声明指定槽位必须为空 */
    public CustomSlotBuilder emptySlot(int index) {
        this.slots.add(new QuickSlotCraftingRecipe.SlotIngredient(index, Optional.empty()));
        return this;
    }

    /** 设置配方分组 */
    public CustomSlotBuilder group(String group) {
        this.group = group;
        return this;
    }

    /** 解锁条件：玩家获得某物品（本库简化实现，不写入 JSON） */
    public CustomSlotBuilder unlockedBy(String name, ItemLike item) {
        return this;
    }

    /** 解锁条件：玩家获得某标签下的物品（本库简化实现，不写入 JSON） */
    public CustomSlotBuilder unlockedBy(String name, TagKey<Item> tag) {
        return this;
    }

    /** 构建配方对象并输出到 RecipeOutput（JSON 由 Serializer codec 自动序列化） */
    public void save() {
        ResourceLocation id = ResourceLocation.parse(name);
        ItemStack resultStack = new ItemStack(result, count);

        // 构建配方对象（RecipeOutput 会通过 Serializer 的 codec 自动序列化为 JSON，含 type 字段）
        QuickCraftingRecipeSerializer serializer = recipeEntry.serializer();
        QuickSlotCraftingRecipe recipe = new QuickSlotCraftingRecipe(
                serializer, id, resultStack, group, new ArrayList<>(slots));

        // 输出配方（advancement 传 null 表示不生成解锁条件）
        output.accept(id, recipe, null);
    }
}
