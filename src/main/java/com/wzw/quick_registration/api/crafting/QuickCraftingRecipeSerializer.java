package com.wzw.quick_registration.api.crafting;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * 通用自定义合成配方序列化器
 * <p>
 * 一个 Serializer 实例服务于所有 3 种配方实现（shaped / shapeless / slot_based），
 * 通过 JSON 中的 {@code recipe_format} 字段分派。每个实例由 RecipeTypeBuilder
 * 外部注入对应的 {@link RecipeType}（不要在此处创建 RecipeType，也不要注册到 DeferredRegister）。
 * <p>
 * 1.21.1 中 {@link RecipeSerializer} 通过 {@link #codec()}（{@link MapCodec}）与
 * {@link #streamCodec()}（{@link StreamCodec}）工作。本类使用一个自定义 MapCodec，
 * 在 decode 时将输入转换为 {@link JsonObject} 并调用 {@link #fromJson} 分派解析，
 * 在 encode 时将配方序列化为 JsonObject 后写回 RecordBuilder，从而保留与原版
 * fromJson 风格一致的分派逻辑。
 */
public class QuickCraftingRecipeSerializer implements RecipeSerializer<QuickCraftingRecipe> {

    /** 此 serializer 对应的 RecipeType（由 RecipeTypeBuilder 外部注入） */
    private final RecipeType<QuickCraftingRecipe> recipeType;

    /** JSON MapCodec：桥接到 {@link #fromJson} 的分派逻辑 */
    private final MapCodec<QuickCraftingRecipe> codec = new MapCodec<>() {
        @Override
        public <T> DataResult<QuickCraftingRecipe> decode(DynamicOps<T> ops, MapLike<T> input) {
            if (!(ops instanceof RegistryOps<T> regOps)) {
                return DataResult.error(() -> "QuickCraftingRecipe 需要 RegistryOps 进行解析");
            }
            // 切换到 JsonOps 元素类型，同时保留注册表访问
            RegistryOps<JsonElement> jsonOps = regOps.withParent(JsonOps.INSTANCE);
            JsonObject json = toJsonObject(ops, input);
            // codec 解码阶段无真实 id（id 由 RecipeHolder 外部注入），此处使用占位 id
            ResourceLocation id = ResourceLocation.parse("quick_registration:codec_decoded");
            try {
                return DataResult.success(QuickCraftingRecipeSerializer.this.fromJson(id, json, jsonOps));
            } catch (Exception e) {
                return DataResult.error(() -> "解析 QuickCraftingRecipe 失败: " + e.getMessage());
            }
        }

        @Override
        public <T> RecordBuilder<T> encode(QuickCraftingRecipe recipe, DynamicOps<T> ops, RecordBuilder<T> prefix) {
            JsonObject json;
            if (recipe instanceof QuickCombinedRecipe combined) {
                // COMBINED 配方需要 RegistryOps 解析 FluidIngredient Holder 引用
                if (ops instanceof RegistryOps<T> regOps) {
                    RegistryOps<JsonElement> jsonOps = regOps.withParent(JsonOps.INSTANCE);
                    json = QuickCombinedRecipe.toJsonObject(combined, jsonOps);
                } else {
                    // 非 RegistryOps 场景（极少触发），降级为走不带 ops 的默认分支（会抛异常）
                    json = recipeToJsonObject(recipe);
                }
            } else {
                json = recipeToJsonObject(recipe);
            }
            for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
                prefix.add(entry.getKey(), JsonOps.INSTANCE.convertTo(ops, entry.getValue()));
            }
            return prefix;
        }

        @Override
        public <T> Stream<T> keys(DynamicOps<T> ops) {
            return Stream.of("recipe_format", "group", "result", "pattern", "key", "mirrored",
                            "ingredients", "slots", "item_ingredients", "fluid_ingredients")
                    .map(ops::createString);
        }
    };

    /** 网络流编解码：写 format + group + result + 子类相关字段 */
    private final StreamCodec<RegistryFriendlyByteBuf, QuickCraftingRecipe> streamCodec =
            StreamCodec.of(this::toNetwork, this::fromNetwork);

    public QuickCraftingRecipeSerializer(RecipeType<QuickCraftingRecipe> recipeType) {
        this.recipeType = recipeType;
    }

    /** 获取此 serializer 对应的 RecipeType */
    public RecipeType<QuickCraftingRecipe> getRecipeType() {
        return recipeType;
    }

    @Override
    public MapCodec<QuickCraftingRecipe> codec() {
        return codec;
    }

    @Override
    public StreamCodec<RegistryFriendlyByteBuf, QuickCraftingRecipe> streamCodec() {
        return streamCodec;
    }

    // ============================================================
    // JSON 解析（fromJson）
    // ============================================================

    /**
     * 从 JSON 解析配方（公开入口，使用 {@link HolderLookup.Provider}）
     *
     * @param id        配方 id
     * @param json      完整配方 JSON
     * @param registries 注册表访问
     */
    public QuickCraftingRecipe fromJson(ResourceLocation id, JsonObject json, HolderLookup.Provider registries) {
        RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, registries);
        return fromJson(id, json, ops);
    }

    /**
     * 从 JSON 解析配方（使用已构造的 {@link RegistryOps}，按 {@code recipe_format} 分派）
     */
    QuickCraftingRecipe fromJson(ResourceLocation id, JsonObject json, RegistryOps<JsonElement> ops) {
        ItemStack result = getOrThrow(ItemStack.STRICT_CODEC.parse(ops, GsonHelper.getAsJsonObject(json, "result")), "result");
        String group = GsonHelper.getAsString(json, "group", "");
        String format = GsonHelper.getAsString(json, "recipe_format", "shaped");
        return switch (format) {
            case "shaped" -> QuickShapedCraftingRecipe.fromJson(this, id, group, result, json, ops);
            case "shapeless" -> QuickShapelessCraftingRecipe.fromJson(this, id, group, result, json, ops);
            case "slot_based" -> QuickSlotCraftingRecipe.fromJson(this, id, group, result, json, ops);
            case "combined" -> QuickCombinedRecipe.fromJson(this, id, group, result, json, ops);
            default -> throw new IllegalStateException("未知的 recipe_format: " + format);
        };
    }

    // ============================================================
    // JSON 序列化（encode 用）
    // ============================================================

    /** 将配方序列化为完整 JsonObject（在 JsonOps 空间构建，再逐字段转回目标 ops） */
    private static JsonObject recipeToJsonObject(QuickCraftingRecipe recipe) {
        JsonObject json = new JsonObject();
        json.addProperty("group", recipe.getGroup());
        json.add("result", encodeToJson(ItemStack.STRICT_CODEC, recipe.result));

        if (recipe instanceof QuickShapedCraftingRecipe shaped) {
            json.addProperty("recipe_format", "shaped");
            encodeShaped(shaped, json);
        } else if (recipe instanceof QuickShapelessCraftingRecipe shapeless) {
            json.addProperty("recipe_format", "shapeless");
            JsonArray arr = new JsonArray();
            for (Ingredient ing : shapeless.getIngredients()) {
                arr.add(encodeToJson(Ingredient.CODEC_NONEMPTY, ing));
            }
            json.add("ingredients", arr);
        } else if (recipe instanceof QuickSlotCraftingRecipe slot) {
            json.addProperty("recipe_format", "slot_based");
            JsonArray arr = new JsonArray();
            for (QuickSlotCraftingRecipe.SlotIngredient si : slot.getSlots()) {
                JsonObject o = new JsonObject();
                o.addProperty("slot", si.slot());
                if (si.ingredient().isPresent()) {
                    JsonElement ingEl = encodeToJson(Ingredient.CODEC_NONEMPTY, si.ingredient().get());
                    if (ingEl.isJsonObject()) {
                        for (Map.Entry<String, JsonElement> e : ingEl.getAsJsonObject().entrySet()) {
                            o.add(e.getKey(), e.getValue());
                        }
                    } else if (ingEl.isJsonArray()) {
                        o.add("items", ingEl);
                    }
                }
                arr.add(o);
            }
            json.add("slots", arr);
        } else if (recipe instanceof QuickCombinedRecipe combined) {
            // COMBINED 模式: 需要 RegistryOps 写入 FluidIngredient 等 Holder 引用
            // 这里用 null ops 占位；真正 MapCodec.encode 路径会在下方通过 toJsonObject(combined, ops) 覆盖。
            // 这个分支仅在外部直接调用 recipeToJsonObject(...) (如 tests) 时触发，
            // 实际 codec 路径永远调用下方带有 ops 参数的重载。
            throw new UnsupportedOperationException(
                    "QuickCombinedRecipe 需要 RegistryOps 进行序列化，请使用 " +
                            "QuickCombinedRecipe.toJsonObject(combined, RegistryOps) 方法");
        } else {
            throw new IllegalStateException("未知的配方类型: " + recipe.getClass());
        }
        return json;
    }

    /** 序列化有序合成到 JSON（重建 pattern + key） */
    private static void encodeShaped(QuickShapedCraftingRecipe shaped, JsonObject json) {
        int width = shaped.getWidth();
        int height = shaped.getHeight();
        NonNullList<Ingredient> ings = shaped.getIngredients();
        // 为每个非空成分分配字符（'A' 起递增）
        Map<Ingredient, Character> charMap = new LinkedHashMap<>();
        char next = 'A';
        for (Ingredient ing : ings) {
            if (!ing.isEmpty() && !charMap.containsKey(ing)) {
                charMap.put(ing, next++);
            }
        }
        JsonArray patternArr = new JsonArray();
        for (int row = 0; row < height; row++) {
            StringBuilder sb = new StringBuilder();
            for (int col = 0; col < width; col++) {
                Ingredient ing = ings.get(col + row * width);
                sb.append(ing.isEmpty() ? ' ' : charMap.get(ing));
            }
            patternArr.add(sb.toString());
        }
        json.add("pattern", patternArr);
        JsonObject keyObj = new JsonObject();
        for (Map.Entry<Ingredient, Character> e : charMap.entrySet()) {
            keyObj.add(String.valueOf(e.getValue()), encodeToJson(Ingredient.CODEC_NONEMPTY, e.getKey()));
        }
        json.add("key", keyObj);
        json.addProperty("mirrored", shaped.isMirrored());
    }

    /** 用 JsonOps 编码一个值为 JsonElement（结果物品 / 成分等） */
    private static <A> JsonElement encodeToJson(Codec<A> codec, A value) {
        return codec.encodeStart(JsonOps.INSTANCE, value).result()
                .orElseThrow(() -> new IllegalStateException("编码失败: " + value));
    }

    /** 解析 DataResult，失败抛 IllegalStateException */
    private static <X> X getOrThrow(DataResult<X> result, String context) {
        return result.result().orElseThrow(() -> new IllegalStateException(
                context + ": " + result.error().map(DataResult.Error::message).orElse("解析失败")));
    }

    // ============================================================
    // 网络编解码（toNetwork / fromNetwork）
    // ============================================================

    private void toNetwork(RegistryFriendlyByteBuf buf, QuickCraftingRecipe recipe) {
        String format;
        if (recipe instanceof QuickShapedCraftingRecipe) {
            format = "shaped";
        } else if (recipe instanceof QuickShapelessCraftingRecipe) {
            format = "shapeless";
        } else if (recipe instanceof QuickSlotCraftingRecipe) {
            format = "slot_based";
        } else if (recipe instanceof QuickCombinedRecipe) {
            format = "combined";
        } else {
            throw new IllegalStateException("未知的配方类型: " + recipe.getClass());
        }
        buf.writeUtf(format);
        buf.writeUtf(recipe.getGroup());
        ItemStack.STREAM_CODEC.encode(buf, recipe.result);
        switch (format) {
            case "shaped" -> writeShaped(buf, (QuickShapedCraftingRecipe) recipe);
            case "shapeless" -> writeShapeless(buf, (QuickShapelessCraftingRecipe) recipe);
            case "slot_based" -> writeSlot(buf, (QuickSlotCraftingRecipe) recipe);
            case "combined" -> QuickCombinedRecipe.writeCombined(buf, (QuickCombinedRecipe) recipe);
        }
    }

    private QuickCraftingRecipe fromNetwork(RegistryFriendlyByteBuf buf) {
        String format = buf.readUtf();
        String group = buf.readUtf();
        ItemStack result = ItemStack.STREAM_CODEC.decode(buf);
        ResourceLocation id = ResourceLocation.parse("quick_registration:network");
        return switch (format) {
            case "shaped" -> readShaped(id, group, result, buf);
            case "shapeless" -> readShapeless(id, group, result, buf);
            case "slot_based" -> readSlot(id, group, result, buf);
            case "combined" -> QuickCombinedRecipe.readCombined(this, id, group, result, buf);
            default -> throw new IllegalStateException("未知 recipe_format (网络): " + format);
        };
    }

    private static void writeShaped(RegistryFriendlyByteBuf buf, QuickShapedCraftingRecipe r) {
        buf.writeVarInt(r.getWidth());
        buf.writeVarInt(r.getHeight());
        buf.writeBoolean(r.isMirrored());
        for (Ingredient ing : r.getIngredients()) {
            Ingredient.CONTENTS_STREAM_CODEC.encode(buf, ing);
        }
    }

    private QuickShapedCraftingRecipe readShaped(ResourceLocation id, String group, ItemStack result, RegistryFriendlyByteBuf buf) {
        int width = buf.readVarInt();
        int height = buf.readVarInt();
        boolean mirrored = buf.readBoolean();
        NonNullList<Ingredient> ings = NonNullList.withSize(width * height, Ingredient.EMPTY);
        for (int i = 0; i < width * height; i++) {
            ings.set(i, Ingredient.CONTENTS_STREAM_CODEC.decode(buf));
        }
        return new QuickShapedCraftingRecipe(this, id, result, group, width, height, ings, mirrored);
    }

    private static void writeShapeless(RegistryFriendlyByteBuf buf, QuickShapelessCraftingRecipe r) {
        buf.writeVarInt(r.getIngredients().size());
        for (Ingredient ing : r.getIngredients()) {
            Ingredient.CONTENTS_STREAM_CODEC.encode(buf, ing);
        }
    }

    private QuickShapelessCraftingRecipe readShapeless(ResourceLocation id, String group, ItemStack result, RegistryFriendlyByteBuf buf) {
        int n = buf.readVarInt();
        NonNullList<Ingredient> ings = NonNullList.withSize(n, Ingredient.EMPTY);
        for (int i = 0; i < n; i++) {
            ings.set(i, Ingredient.CONTENTS_STREAM_CODEC.decode(buf));
        }
        return new QuickShapelessCraftingRecipe(this, id, result, group, ings);
    }

    private static void writeSlot(RegistryFriendlyByteBuf buf, QuickSlotCraftingRecipe r) {
        List<QuickSlotCraftingRecipe.SlotIngredient> slots = r.getSlots();
        buf.writeVarInt(slots.size());
        for (QuickSlotCraftingRecipe.SlotIngredient si : slots) {
            buf.writeVarInt(si.slot());
            buf.writeBoolean(si.ingredient().isPresent());
            if (si.ingredient().isPresent()) {
                Ingredient.CONTENTS_STREAM_CODEC.encode(buf, si.ingredient().get());
            }
        }
    }

    private QuickSlotCraftingRecipe readSlot(ResourceLocation id, String group, ItemStack result, RegistryFriendlyByteBuf buf) {
        int n = buf.readVarInt();
        java.util.List<QuickSlotCraftingRecipe.SlotIngredient> slots = new java.util.ArrayList<>();
        for (int i = 0; i < n; i++) {
            int slot = buf.readVarInt();
            boolean has = buf.readBoolean();
            Optional<Ingredient> ing = has
                    ? Optional.of(Ingredient.CONTENTS_STREAM_CODEC.decode(buf))
                    : Optional.empty();
            slots.add(new QuickSlotCraftingRecipe.SlotIngredient(slot, ing));
        }
        return new QuickSlotCraftingRecipe(this, id, result, group, slots);
    }

    // ============================================================
    // MapLike<T> -> JsonObject 转换（codec decode 用）
    // ============================================================

    /** 将 {@link MapLike} 转换为 {@link JsonObject}（按任意支持 ops 通用转换） */
    private static <T> JsonObject toJsonObject(DynamicOps<T> ops, MapLike<T> input) {
        JsonObject json = new JsonObject();
        input.entries().forEach(pair -> {
            Optional<String> keyOpt = ops.getStringValue(pair.getFirst()).result();
            if (keyOpt.isPresent()) {
                JsonElement val = ops.convertTo(JsonOps.INSTANCE, pair.getSecond());
                json.add(keyOpt.get(), val);
            }
        });
        return json;
    }
}
