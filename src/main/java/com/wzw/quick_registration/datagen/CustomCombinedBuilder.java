package com.wzw.quick_registration.datagen;

import com.wzw.quick_registration.api.QuickCraftingRecipeEntry;
import com.wzw.quick_registration.api.crafting.QuickCombinedRecipe;
import com.wzw.quick_registration.api.crafting.QuickCraftingRecipeSerializer;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.crafting.FluidIngredient;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 自定义合成台 - COMBINED（物品 + 流体 → 物品）配方构建器。
 * <p>
 * 生成的 JSON 结构（对应 QuickCraftingRecipeSerializer 中 "combined" 格式）：
 * <pre>{@code
 * {
 *   "type": "<modid>:<recipe_type>",
 *   "recipe_format": "combined",
 *   "group": "",
 *   "item_ingredients": [
 *     { "ingredient": {"item": "..."} , "count": 1 },
 *     { "ingredient": {"tag": "..."} , "count": 2 }
 *   ],
 *   "fluid_ingredients": [
 *     { "ingredient": { "fluid": "minecraft:water" }, "amount_mb": 1000 },
 *     { "ingredient": { "tag": "c:molten_iron" }, "amount_mb": 144 }
 *   ],
 *   "result": { "id": "mymod:iron_ingot", "count": 1 }
 * }
 * }</pre>
 * <p>
 * 物品匹配：shapeless 多重集（count 合计必须 ≤ 网格非空槽）。
 * 流体匹配：按顺序填入方块实体的 fluid tanks。
 */
public class CustomCombinedBuilder {
    private final QuickCraftingRecipeEntry recipeEntry;
    private final RecipeOutput output;
    private final String name;
    private final ItemLike result;
    private final int count;
    private final List<Ingredient> itemIngredients = new ArrayList<>();
    private final List<Integer> itemCounts = new ArrayList<>();
    private final List<FluidIngredient> fluidIngredients = new ArrayList<>();
    private final List<Integer> fluidAmounts = new ArrayList<>();
    private String group = "";

    CustomCombinedBuilder(QuickCraftingRecipeEntry recipeEntry, RecipeOutput output,
                          String name, ItemLike result, int count) {
        this.recipeEntry = recipeEntry;
        this.output = output;
        this.name = name;
        this.result = result;
        this.count = count;
    }

    // ============================================================
    //  物品成分
    // ============================================================

    /** 物品成分（数量 1） */
    public CustomCombinedBuilder requires(ItemLike item) {
        return requires(item, 1);
    }

    /** 物品成分（指定数量） */
    public CustomCombinedBuilder requires(ItemLike item, int count) {
        if (count <= 0) throw new IllegalArgumentException("count 必须 > 0: " + count);
        this.itemIngredients.add(Ingredient.of(item));
        this.itemCounts.add(count);
        return this;
    }

    /** 物品标签成分（数量 1） */
    public CustomCombinedBuilder requires(TagKey<Item> tag) {
        return requires(tag, 1);
    }

    /** 物品标签成分（指定数量） */
    public CustomCombinedBuilder requires(TagKey<Item> tag, int count) {
        if (count <= 0) throw new IllegalArgumentException("count 必须 > 0: " + count);
        this.itemIngredients.add(Ingredient.of(tag));
        this.itemCounts.add(count);
        return this;
    }

    /** 物品 Ingredient（数量 1） */
    public CustomCombinedBuilder requires(Ingredient ingredient) {
        return requires(ingredient, 1);
    }

    /** 物品 Ingredient（指定数量） */
    public CustomCombinedBuilder requires(Ingredient ingredient, int count) {
        if (count <= 0) throw new IllegalArgumentException("count 必须 > 0: " + count);
        this.itemIngredients.add(ingredient);
        this.itemCounts.add(count);
        return this;
    }

    // ============================================================
    //  流体成分
    // ============================================================

    /** 流体成分（按 mb） */
    public CustomCombinedBuilder fluid(Fluid fluid, int mb) {
        if (mb <= 0) throw new IllegalArgumentException("mb 必须 > 0: " + mb);
        this.fluidIngredients.add(FluidIngredient.of(fluid));
        this.fluidAmounts.add(mb);
        return this;
    }

    /** 流体桶（1000 mb） */
    public CustomCombinedBuilder fluidBucket(Fluid fluid) {
        return fluid(fluid, 1000);
    }

    /** 流体标签成分（按 mb） */
    public CustomCombinedBuilder fluid(TagKey<Fluid> tag, int mb) {
        if (mb <= 0) throw new IllegalArgumentException("mb 必须 > 0: " + mb);
        this.fluidIngredients.add(FluidIngredient.tag(tag));
        this.fluidAmounts.add(mb);
        return this;
    }

    /** 流体 Ingredient（按 mb） */
    public CustomCombinedBuilder fluid(FluidIngredient ingredient, int mb) {
        if (mb <= 0) throw new IllegalArgumentException("mb 必须 > 0: " + mb);
        this.fluidIngredients.add(ingredient);
        this.fluidAmounts.add(mb);
        return this;
    }

    /** 设置配方分组 */
    public CustomCombinedBuilder group(String group) {
        this.group = group;
        return this;
    }

    /** 占位解锁条件（不写入 JSON） */
    public CustomCombinedBuilder unlockedBy(String name, ItemLike item) { return this; }
    public CustomCombinedBuilder unlockedBy(String name, TagKey<Item> tag) { return this; }

    /** 构建配方对象并输出（使用 RegistryOps 解析流体 Holder） */
    public void save() {
        int expectedFluidTanks = recipeEntry.fluidTanks();
        if (fluidIngredients.size() > expectedFluidTanks) {
            throw new IllegalStateException(
                    "配方 " + name + " 声明了 " + fluidIngredients.size() + " 种流体，" +
                    "但合成台只配置了 " + expectedFluidTanks + " 个流体槽。");
        }

        ResourceLocation id = ResourceLocation.parse(name);
        ItemStack resultStack = new ItemStack(result, count);

        Ingredient[] items = itemIngredients.toArray(Ingredient[]::new);
        NonNullList<Ingredient> itemNonNull = NonNullList.of(Ingredient.EMPTY, items);
        int[] iCounts = itemCounts.stream().mapToInt(Integer::intValue).toArray();
        FluidIngredient[] fluids = fluidIngredients.toArray(FluidIngredient[]::new);
        int[] fAmounts = fluidAmounts.stream().mapToInt(Integer::intValue).toArray();

        QuickCraftingRecipeSerializer serializer = recipeEntry.serializer();
        QuickCombinedRecipe recipe = new QuickCombinedRecipe(
                serializer, id, resultStack, group, itemNonNull, iCounts, Arrays.asList(fluids), fAmounts);

        output.accept(id, recipe, null);
    }
}
