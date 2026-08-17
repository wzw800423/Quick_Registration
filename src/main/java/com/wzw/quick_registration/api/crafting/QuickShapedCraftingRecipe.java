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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 有序合成配方
 * <p>
 * 将输入容器视为方阵网格（{@code size()} 必须为完全平方数，如 3x3=9、2x2=4），
 * pattern 锚定在网格左上角，占据 {@code width×height} 区域；区域外的格必须为空。
 * 当 {@code mirrored} 为 true 时，额外尝试水平镜像匹配。
 * <p>
 * 成分列表 {@link #ingredients} 按 {@code width×height} 行优先排列，
 * pattern 中的空格用 {@link Ingredient#EMPTY} 占位（与原版 ShapedRecipePattern 一致）。
 */
public class QuickShapedCraftingRecipe extends QuickCraftingRecipe {
    /** pattern 宽度（列数） */
    private final int width;
    /** pattern 高度（行数） */
    private final int height;
    /** width×height 行优先排列的成分列表，空格用 {@link Ingredient#EMPTY} 占位 */
    private final NonNullList<Ingredient> ingredients;
    /** 是否允许水平镜像匹配 */
    private final boolean mirrored;
    /** 创建此配方的 serializer（用于 getSerializer / getType） */
    private final QuickCraftingRecipeSerializer serializer;

    public QuickShapedCraftingRecipe(QuickCraftingRecipeSerializer serializer,
                                     ResourceLocation id, ItemStack result, String group,
                                     int width, int height, NonNullList<Ingredient> ingredients, boolean mirrored) {
        super(id, result, group);
        this.serializer = serializer;
        this.width = width;
        this.height = height;
        this.ingredients = ingredients;
        this.mirrored = mirrored;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public boolean isMirrored() {
        return mirrored;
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
        int size = input.size();
        int gridDim = (int) Math.floor(Math.sqrt((double) size));
        // 仅支持方阵网格（如 3x3、2x2）
        if (gridDim * gridDim != size) return false;
        if (gridDim < width || gridDim < height) return false;

        boolean normal = matchesAt(input, gridDim, false);
        boolean mirror = mirrored && matchesAt(input, gridDim, true);
        if (!normal && !mirror) return false;

        // pattern 范围外的所有格必须为空
        for (int row = 0; row < gridDim; row++) {
            for (int col = 0; col < gridDim; col++) {
                if (col >= width || row >= height) {
                    if (!input.getItem(col + row * gridDim).isEmpty()) return false;
                }
            }
        }
        return true;
    }

    /** 检查 pattern 是否在指定镜像模式下匹配 */
    private boolean matchesAt(RecipeInput input, int gridDim, boolean mirror) {
        for (int row = 0; row < height; row++) {
            for (int col = 0; col < width; col++) {
                int idx = mirror ? (width - 1 - col + row * gridDim) : (col + row * gridDim);
                Ingredient ing = ingredients.get(col + row * width);
                if (!ing.test(input.getItem(idx))) return false;
            }
        }
        return true;
    }

    /**
     * 从 JSON 解析有序合成配方
     *
     * @param serializer 所属 serializer（用于 getSerializer / getType）
     * @param id         配方 id
     * @param group      配方分组
     * @param result     结果物品
     * @param json       完整配方 JSON（包含 pattern / key / mirrored）
     * @param registries 注册表访问
     */
    public static QuickShapedCraftingRecipe fromJson(QuickCraftingRecipeSerializer serializer,
                                                     ResourceLocation id, String group, ItemStack result,
                                                     JsonObject json, HolderLookup.Provider registries) {
        RegistryOps<JsonElement> ops = RegistryOps.create(com.mojang.serialization.JsonOps.INSTANCE, registries);
        return fromJson(serializer, id, group, result, json, ops);
    }

    /** 使用已构造的 {@link RegistryOps} 解析（供 Serializer 编解码内部使用） */
    static QuickShapedCraftingRecipe fromJson(QuickCraftingRecipeSerializer serializer,
                                              ResourceLocation id, String group, ItemStack result,
                                              JsonObject json, RegistryOps<JsonElement> ops) {
        JsonArray patternArr = GsonHelper.getAsJsonArray(json, "pattern");
        List<String> pattern = new ArrayList<>();
        for (JsonElement e : patternArr) {
            pattern.add(GsonHelper.convertToString(e, "pattern"));
        }
        if (pattern.isEmpty()) {
            throw new IllegalStateException("pattern 不能为空");
        }

        JsonObject keyObj = GsonHelper.getAsJsonObject(json, "key");
        Map<Character, Ingredient> key = new HashMap<>();
        for (Map.Entry<String, JsonElement> e : keyObj.entrySet()) {
            String k = e.getKey();
            if (k.length() != 1) {
                throw new IllegalStateException("key 符号必须为单字符: '" + k + "'");
            }
            char c = k.charAt(0);
            if (c == ' ') {
                throw new IllegalStateException("' ' 是保留符号，不能作为 key");
            }
            Ingredient ing = getOrThrow(Ingredient.CODEC_NONEMPTY.parse(ops, e.getValue()), "key['" + c + "']");
            key.put(c, ing);
        }

        boolean mirrored = GsonHelper.getAsBoolean(json, "mirrored", true);

        int height = pattern.size();
        int width = pattern.get(0).length();
        for (String row : pattern) {
            if (row.length() != width) {
                throw new IllegalStateException("pattern 每行宽度必须一致");
            }
        }

        NonNullList<Ingredient> ingredients = NonNullList.withSize(width * height, Ingredient.EMPTY);
        for (int row = 0; row < height; row++) {
            String rowStr = pattern.get(row);
            for (int col = 0; col < width; col++) {
                char ch = rowStr.charAt(col);
                if (ch != ' ') {
                    Ingredient ing = key.get(ch);
                    if (ing == null) {
                        throw new IllegalStateException("pattern 引用了未定义的符号: '" + ch + "'");
                    }
                    ingredients.set(col + row * width, ing);
                }
            }
        }

        return new QuickShapedCraftingRecipe(serializer, id, result, group, width, height, ingredients, mirrored);
    }
}
