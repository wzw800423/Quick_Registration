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
import java.util.Optional;

/**
 * 命名槽位合成配方
 * <p>
 * 按声明的 slot index 逐一检查容器对应位置：声明了成分的槽必须匹配，未声明成分（空 ingredient）
 * 的槽必须为空；未在 slots 中声明的槽也必须为空。
 */
public class QuickSlotCraftingRecipe extends QuickCraftingRecipe {
    /** 声明的槽位列表 */
    private final List<SlotIngredient> slots;
    /** 创建此配方的 serializer（用于 getSerializer / getType） */
    private final QuickCraftingRecipeSerializer serializer;
    /** 预计算的已声明槽位索引数组（构造时一次性计算，避免 matches() 热路径中分配 HashSet） */
    private final int[] declaredSlots;
    /** 已声明槽位的最大索引 +1（用于快速判断输入尺寸是否足够） */
    private final int minInputSize;
    /** 预计算的已声明槽位掩码：declaredMask[i]=true 表示槽 i 已声明（构造时一次性计算） */
    private final boolean[] declaredMask;

    /**
     * 单个槽位声明
     *
     * @param slot      槽位 index
     * @param ingredient 该槽要求的成分；为空表示要求该槽为空
     */
    public record SlotIngredient(int slot, Optional<Ingredient> ingredient) {
    }

    public QuickSlotCraftingRecipe(QuickCraftingRecipeSerializer serializer,
                                   ResourceLocation id, ItemStack result, String group,
                                   List<SlotIngredient> slots) {
        super(id, result, group);
        this.serializer = serializer;
        this.slots = slots;
        // 一次性预计算 declaredSlots 数组，matches() 不再分配任何集合
        this.declaredSlots = new int[slots.size()];
        int maxSlot = -1;
        for (int i = 0; i < slots.size(); i++) {
            int s = slots.get(i).slot();
            this.declaredSlots[i] = s;
            if (s > maxSlot) maxSlot = s;
        }
        this.minInputSize = maxSlot + 1;
        // 预计算掩码：matches() 中直接读取，零分配
        this.declaredMask = new boolean[this.minInputSize];
        for (int idx : this.declaredSlots) {
            this.declaredMask[idx] = true;
        }
    }

    public List<SlotIngredient> getSlots() {
        return slots;
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> list = NonNullList.create();
        for (SlotIngredient si : slots) {
            si.ingredient().ifPresent(list::add);
        }
        return list;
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
        // 快速尺寸检查（避免声明槽位超出输入范围）
        if (size < minInputSize) return false;
        // 检查每个已声明的槽位
        for (int i = 0; i < slots.size(); i++) {
            SlotIngredient si = slots.get(i);
            int slotIdx = declaredSlots[i];   // 直接读取预计算索引
            if (slotIdx < 0 || slotIdx >= size) return false;
            ItemStack stack = input.getItem(slotIdx);
            if (si.ingredient().isPresent()) {
                if (!si.ingredient().get().test(stack)) return false;
            } else {
                // 空 ingredient 要求该槽为空
                if (!stack.isEmpty()) return false;
            }
        }
        // 检查未声明的槽必须为空 —— 使用预计算的 declaredMask（零分配）
        // 0..minInputSize-1 范围用掩码字段；minInputSize..size-1 必为未声明
        for (int i = 0; i < minInputSize; i++) {
            if (!declaredMask[i] && !input.getItem(i).isEmpty()) return false;
        }
        for (int i = minInputSize; i < size; i++) {
            if (!input.getItem(i).isEmpty()) return false;
        }
        return true;
    }

    /**
     * 从 JSON 解析命名槽位合成配方
     *
     * @param serializer 所属 serializer（用于 getSerializer / getType）
     * @param id         配方 id
     * @param group      配方分组
     * @param result     结果物品
     * @param json       完整配方 JSON（包含 slots 数组）
     * @param registries 注册表访问
     */
    public static QuickSlotCraftingRecipe fromJson(QuickCraftingRecipeSerializer serializer,
                                                   ResourceLocation id, String group, ItemStack result,
                                                   JsonObject json, HolderLookup.Provider registries) {
        RegistryOps<JsonElement> ops = RegistryOps.create(com.mojang.serialization.JsonOps.INSTANCE, registries);
        return fromJson(serializer, id, group, result, json, ops);
    }

    /** 使用已构造的 {@link RegistryOps} 解析（供 Serializer 编解码内部使用） */
    static QuickSlotCraftingRecipe fromJson(QuickCraftingRecipeSerializer serializer,
                                            ResourceLocation id, String group, ItemStack result,
                                            JsonObject json, RegistryOps<JsonElement> ops) {
        JsonArray arr = GsonHelper.getAsJsonArray(json, "slots");
        List<SlotIngredient> slots = new ArrayList<>();
        for (JsonElement e : arr) {
            JsonObject o = e.getAsJsonObject();
            int slot = GsonHelper.getAsInt(o, "slot");
            Optional<Ingredient> ing;
            if (o.has("item") || o.has("tag")) {
                // 提取 item / tag 字段构造成分对象（避免 slot 字段干扰解析）
                JsonObject ingObj = new JsonObject();
                if (o.has("item")) ingObj.add("item", o.get("item"));
                if (o.has("tag")) ingObj.add("tag", o.get("tag"));
                ing = Optional.of(getOrThrow(Ingredient.CODEC_NONEMPTY.parse(ops, ingObj), "slots[" + slot + "]"));
            } else if (o.has("items")) {
                // items 数组形式
                ing = Optional.of(getOrThrow(Ingredient.CODEC_NONEMPTY.parse(ops, o.get("items")), "slots[" + slot + "]"));
            } else {
                // 省略 item/tag/items 视为要求该槽为空
                ing = Optional.empty();
            }
            slots.add(new SlotIngredient(slot, ing));
        }
        return new QuickSlotCraftingRecipe(serializer, id, result, group, slots);
    }
}
