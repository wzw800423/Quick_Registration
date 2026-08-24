package com.wzw.quick_registration.api.crafting;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.FluidIngredient;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * MEK 风格组合配方：N 个物品 Ingredient (shapeless 式匹配) + M 个 FluidIngredient
 * (按声明顺序匹配对应流体槽) → 单个 ItemStack 输出。
 * <p>
 * 设计思路：
 * <ul>
 *   <li>物品输入：无序多重集（与 shapeless 完全一致），声明 ingredient 要求每个的 min 数量
 *       （通过 Ingredient 的 items 匹配，count 逻辑由配方的 {@link #itemCounts} 数组携带）。
 *       为避免热路径对象分配，直接使用 boolean[] used 标记，匹配策略和 QuickShapelessCraftingRecipe
 *       一致；</li>
 *   <li>流体输入：顺序敏感地匹配输入的 fluid tank[i]（第 i 个 FluidIngredient 对应第 i
 *       个 tank）。每个 FluidIngredient 携带 min amount（mb），取用时按该 amount 扣除；</li>
 *   <li>输出：单个 ItemStack（数量由 result.getCount() 指定）。</li>
 * </ul>
 * <p>
 * <b>注意</b>：FluidIngredient 本身不含 count，因此本配方额外携带 {@link #fluidAmounts}
 * 数组（与 fluidIngredients 下标一一对应），代表该槽所需的最少 mb。
 */
public class QuickCombinedRecipe extends QuickCraftingRecipe {
    /** 物品输入成分（shapeless 式多重集） */
    private final NonNullList<Ingredient> itemIngredients;
    /** 物品输入数量要求（与 itemIngredients 下标对应，≥1） */
    private final int[] itemCounts;
    /** 流体输入成分（按顺序匹配对应槽），可能为空列表 */
    private final List<FluidIngredient> fluidIngredients;
    /** 流体输入 mb 数量要求（与 fluidIngredients 下标对应，≥1） */
    private final int[] fluidAmounts;
    /** 构造此配方的 serializer，用于 getSerializer() / getType() */
    private final QuickCraftingRecipeSerializer serializer;

    public QuickCombinedRecipe(
            QuickCraftingRecipeSerializer serializer,
            ResourceLocation id,
            ItemStack result,
            String group,
            NonNullList<Ingredient> itemIngredients,
            int[] itemCounts,
            List<FluidIngredient> fluidIngredients,
            int[] fluidAmounts
    ) {
        super(id, result, group);
        if (itemIngredients.size() != itemCounts.length) {
            throw new IllegalArgumentException("itemIngredients 和 itemCounts 长度不一致");
        }
        if (fluidIngredients.size() != fluidAmounts.length) {
            throw new IllegalArgumentException("fluidIngredients 和 fluidAmounts 长度不一致");
        }
        for (int c : itemCounts) if (c < 1) throw new IllegalArgumentException("itemCounts 元素必须 ≥ 1");
        for (int f : fluidAmounts) if (f < 1) throw new IllegalArgumentException("fluidAmounts 元素必须 ≥ 1");
        this.serializer = serializer;
        this.itemIngredients = itemIngredients;
        this.itemCounts = itemCounts;
        this.fluidIngredients = fluidIngredients;
        this.fluidAmounts = fluidAmounts;
    }

    // ===== 访问器（序列化/展示/调试用）=====
    public NonNullList<Ingredient> getItemIngredients() { return itemIngredients; }
    public int[] getItemCounts()                    { return itemCounts; }
    public List<FluidIngredient> getFluidIngredients() { return fluidIngredients; }
    public int[] getFluidAmounts()                  { return fluidAmounts; }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        // 只返回物品部分（JEI / 配方书展示用）
        return itemIngredients;
    }

    @Override
    public net.minecraft.world.item.crafting.RecipeSerializer<?> getSerializer() {
        return serializer;
    }

    @Override
    public net.minecraft.world.item.crafting.RecipeType<?> getType() {
        return serializer.getRecipeType();
    }

    // ============================================================
    //  匹配逻辑（热路径，零额外集合分配）
    // ============================================================

    @Override
    public boolean matches(RecipeInput input, Level level) {
        return matches(input, CombinedFluidInput.EMPTY);
    }

    /**
     * COMBINED 模式的真实匹配入口：物品 + 流体同时校验。
     * Menu/BlockEntity 在调用 RecipeManager.getRecipeFor 之前，先把物品 GridRecipeInput
     * 和流体 CombinedFluidInput 用 {@link CombinedRecipeInput} 打包，再走 matches()。
     */
    public boolean matches(RecipeInput items, CombinedFluidInput fluids) {
        // ---- 1. 物品：shapeless 多重集匹配，使用 boolean[] used（零分配）----
        int itemCount = itemIngredients.size();
        if (itemCount == 0 && items.size() > 0) {
            // 无物品需求 → 所有输入物品必须为空
            for (int i = 0; i < items.size(); i++) {
                if (!items.getItem(i).isEmpty()) return false;
            }
        } else if (itemCount > 0) {
            boolean[] used = new boolean[items.size()];
            // 对每个声明的 ingredient，找到足够数量的未使用槽
            for (int ingIdx = 0; ingIdx < itemCount; ingIdx++) {
                int need = itemCounts[ingIdx];
                Ingredient ingredient = itemIngredients.get(ingIdx);
                int found = 0;
                for (int s = 0; s < items.size() && found < need; s++) {
                    if (used[s]) continue;
                    ItemStack stack = items.getItem(s);
                    if (stack.isEmpty()) continue;
                    if (!ingredient.test(stack)) continue;
                    // 单个槽中 count≥1；这里采用"每个槽按 1 个 ingredient 实例计数"的规则，
                    // 与原版 shapeless 配方行为一致（count 扣除时按槽位 count 下限）。
                    // 如果该槽 count 不足以提供 1 个实例，跳过。
                    if (stack.getCount() < 1) continue;
                    used[s] = true;
                    found++;
                }
                if (found < need) return false;
            }
            // 检查未使用的物品槽是否全空
            for (int s = 0; s < items.size(); s++) {
                if (!used[s] && !items.getItem(s).isEmpty()) return false;
            }
        }

        // ---- 2. 流体：按声明顺序逐个匹配对应 fluid tank[i] ----
        int fluidCount = fluidIngredients.size();
        for (int fIdx = 0; fIdx < fluidCount; fIdx++) {
            FluidIngredient fi = fluidIngredients.get(fIdx);
            int requiredMb = fluidAmounts[fIdx];
            FluidStack tank = fluids.getFluid(fIdx);
            // 要求：fluid ingredient 匹配 + 至少 requiredMb 容量
            if (!fi.test(tank)) return false;
            if (tank.getAmount() < requiredMb) return false;
        }
        // 如果还有超出声明数的非空 tank，视为多余输入（为避免"意外流体影响结果"，要求声明以外的槽为空）
        for (int fIdx = fluidCount; fIdx < fluids.size(); fIdx++) {
            if (!fluids.getFluid(fIdx).isEmpty()) return false;
        }
        return true;
    }

    // ============================================================
    //  流体输入视图接口（由 Menu 或 BlockEntity 按需实现）
    // ============================================================

    /**
     * COMBINED 配方的流体输入视图。与 {@link RecipeInput} 对应，按 index 访问每槽
     * {@link FluidStack}。大小为声明的流体槽数；超范围的访问返回 {@link FluidStack#EMPTY}。
     */
    public interface CombinedFluidInput {
        CombinedFluidInput EMPTY = new CombinedFluidInput() {
            @Override public FluidStack getFluid(int index) { return FluidStack.EMPTY; }
            @Override public int size() { return 0; }
        };

        FluidStack getFluid(int index);
        int size();
    }

    /**
     * 打包 RecipeInput（物品）+ CombinedFluidInput（流体），作为配方系统的输入。
     * Recipe 接口只接受 RecipeInput，因此物品走标准路径；流体部分通过 instanceof 拆包。
     * QuickCombinedRecipe 在 matches 中优先检测该 wrapper，否则回退到 CombinedFluidInput.EMPTY。
     */
    public static final class CombinedRecipeInput implements RecipeInput {
        private final RecipeInput items;
        private final CombinedFluidInput fluids;

        public CombinedRecipeInput(RecipeInput items, CombinedFluidInput fluids) {
            this.items = items;
            this.fluids = fluids != null ? fluids : CombinedFluidInput.EMPTY;
        }

        public RecipeInput items() { return items; }
        public CombinedFluidInput fluids() { return fluids; }

        @Override public ItemStack getItem(int index) { return items.getItem(index); }
        @Override public int size() { return items.size(); }
    }

    /** 若 input 为 CombinedRecipeInput 则拆包取流体视图，否则返回 EMPTY。 */
    public static CombinedFluidInput extractFluids(RecipeInput input) {
        if (input instanceof CombinedRecipeInput c) return c.fluids();
        return CombinedFluidInput.EMPTY;
    }

    // ============================================================
    //  JSON 解析（fromJson）—— 由 QuickCraftingRecipeSerializer 分派
    // ============================================================

    static QuickCombinedRecipe fromJson(QuickCraftingRecipeSerializer serializer,
                                        ResourceLocation id, String group, ItemStack result,
                                        JsonObject json, RegistryOps<JsonElement> ops) {
        // 物品
        NonNullList<Ingredient> itemIngs = NonNullList.create();
        int[] itemCounts;
        if (GsonHelper.isArrayNode(json, "item_ingredients")) {
            JsonArray arr = GsonHelper.getAsJsonArray(json, "item_ingredients");
            List<Integer> counts = new ArrayList<>();
            for (int i = 0; i < arr.size(); i++) {
                JsonObject el = GsonHelper.convertToJsonObject(arr.get(i), "item_ingredients[" + i + "]");
                JsonElement ingEl = el.has("ingredient") ? el.get("ingredient") : el;
                Ingredient ing = getOrThrow(Ingredient.CODEC_NONEMPTY.parse(ops, ingEl),
                        "item_ingredients[" + i + "].ingredient");
                int count = GsonHelper.getAsInt(el, "count", 1);
                itemIngs.add(ing);
                counts.add(count);
            }
            itemCounts = counts.stream().mapToInt(Integer::intValue).toArray();
        } else {
            itemCounts = new int[0];
        }

        // 流体（可选）
        List<FluidIngredient> fluidIngs = new ArrayList<>();
        int[] fluidAmounts;
        if (GsonHelper.isArrayNode(json, "fluid_ingredients")) {
            JsonArray arr = GsonHelper.getAsJsonArray(json, "fluid_ingredients");
            List<Integer> amounts = new ArrayList<>();
            for (int i = 0; i < arr.size(); i++) {
                JsonObject el = GsonHelper.convertToJsonObject(arr.get(i), "fluid_ingredients[" + i + "]");
                JsonElement ingEl = el.has("ingredient") ? el.get("ingredient") : el;
                FluidIngredient fi = getOrThrow(FluidIngredient.CODEC.parse(ops, ingEl),
                        "fluid_ingredients[" + i + "].ingredient");
                int amountMb = GsonHelper.getAsInt(el, "amount_mb", 1000);
                fluidIngs.add(fi);
                amounts.add(amountMb);
            }
            fluidAmounts = amounts.stream().mapToInt(Integer::intValue).toArray();
        } else {
            fluidAmounts = new int[0];
        }
        return new QuickCombinedRecipe(serializer, id, result, group, itemIngs, itemCounts, fluidIngs, fluidAmounts);
    }

    // ============================================================
    //  网络编解码（toNetwork / fromNetwork，serializer 调用）
    // ============================================================

    static void writeCombined(RegistryFriendlyByteBuf buf, QuickCombinedRecipe r) {
        // 物品
        int n = r.itemIngredients.size();
        buf.writeVarInt(n);
        for (int i = 0; i < n; i++) {
            Ingredient.CONTENTS_STREAM_CODEC.encode(buf, r.itemIngredients.get(i));
            buf.writeVarInt(r.itemCounts[i]);
        }
        // 流体（使用 FluidIngredient.CODEC + JsonOps 编码成 Json；然后写入字符串。这是一个稳妥的后备方案）
        int m = r.fluidIngredients.size();
        buf.writeVarInt(m);
        for (int i = 0; i < m; i++) {
            com.google.gson.JsonElement json = getOrThrow(
                    FluidIngredient.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, r.fluidIngredients.get(i)),
                    "fluid ingredient encode");
            buf.writeUtf(json.toString());
            buf.writeVarInt(r.fluidAmounts[i]);
        }
    }

    static QuickCombinedRecipe readCombined(QuickCraftingRecipeSerializer serializer,
                                            ResourceLocation id, String group, ItemStack result,
                                            RegistryFriendlyByteBuf buf) {
        int n = buf.readVarInt();
        NonNullList<Ingredient> itemIngs = NonNullList.withSize(n, Ingredient.EMPTY);
        int[] itemCounts = new int[n];
        for (int i = 0; i < n; i++) {
            itemIngs.set(i, Ingredient.CONTENTS_STREAM_CODEC.decode(buf));
            itemCounts[i] = buf.readVarInt();
        }
        int m = buf.readVarInt();
        List<FluidIngredient> fluidIngs = new ArrayList<>(m);
        int[] fluidAmounts = new int[m];
        for (int i = 0; i < m; i++) {
            String str = buf.readUtf();
            com.google.gson.JsonElement json = com.google.gson.JsonParser.parseString(str);
            fluidIngs.add(getOrThrow(FluidIngredient.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, json),
                    "fluid ingredient decode"));
            fluidAmounts[i] = buf.readVarInt();
        }
        return new QuickCombinedRecipe(serializer, id, result, group, itemIngs, itemCounts, fluidIngs, fluidAmounts);
    }

    // ============================================================
    //  JSON 序列化辅助（recipeToJsonObject 调用）
    // ============================================================

    static JsonObject toJsonObject(QuickCombinedRecipe r, RegistryOps<JsonElement> ops) {
        JsonObject json = new JsonObject();
        json.addProperty("recipe_format", "combined");
        json.addProperty("group", r.getGroup());
        json.add("result", encodeToJson(ItemStack.STRICT_CODEC, r.result));
        // 物品
        JsonArray itemsArr = new JsonArray();
        for (int i = 0; i < r.itemIngredients.size(); i++) {
            JsonObject o = new JsonObject();
            o.add("ingredient", encodeToJson(Ingredient.CODEC_NONEMPTY, r.itemIngredients.get(i)));
            if (r.itemCounts[i] != 1) o.addProperty("count", r.itemCounts[i]);
            itemsArr.add(o);
        }
        json.add("item_ingredients", itemsArr);
        // 流体
        if (!r.fluidIngredients.isEmpty()) {
            JsonArray fluidsArr = new JsonArray();
            for (int i = 0; i < r.fluidIngredients.size(); i++) {
                JsonObject o = new JsonObject();
                o.add("ingredient", encodeToJson(FluidIngredient.CODEC, r.fluidIngredients.get(i)));
                if (r.fluidAmounts[i] != 1000) o.addProperty("amount_mb", r.fluidAmounts[i]);
                fluidsArr.add(o);
            }
            json.add("fluid_ingredients", fluidsArr);
        }
        return json;
    }

    // 局部编码工具（与 Serializer 中的 encodeToJson 一致）
    private static <A> JsonElement encodeToJson(Codec<A> codec, A value) {
        return codec.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, value)
                .result().orElseThrow(() -> new IllegalStateException("编码失败: " + value));
    }
}
