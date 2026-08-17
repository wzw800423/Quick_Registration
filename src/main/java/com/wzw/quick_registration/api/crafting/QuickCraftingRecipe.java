package com.wzw.quick_registration.api.crafting;

import com.mojang.serialization.DataResult;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * 自定义合成配方抽象基类
 * <p>
 * 使用 {@link RecipeInput} 作为输入类型（比 {@code CraftingInput} 更通用），
 * 可适配任何实现了 {@code RecipeInput} 的输入（工作台 3x3、玩家背包 2x2 合成区、自定义容器等）。
 * <p>
 * 1.21.1 中 {@link Recipe} 不再持有 id（id 由 {@code RecipeHolder} 外部管理），
 * 但本类仍保留 id 字段以便程序化构造与调试；从数据包加载时真实 id 由 RecipeHolder 注入。
 * <p>
 * {@link #getSerializer()} 与 {@link #getType()} 留作抽象，由子类持有对应的
 * {@link QuickCraftingRecipeSerializer} 引用并返回其 serializer / recipeType，
 * 以支持 RecipeTypeBuilder 外部注入（一个 serializer 实例对应一个 RecipeType）。
 */
public abstract class QuickCraftingRecipe implements Recipe<RecipeInput> {
    /** 配方标识（程序化构造时使用；从数据包加载时由 RecipeHolder 提供真实 id） */
    protected final ResourceLocation id;
    /** 合成结果 */
    protected final ItemStack result;
    /** 配方分组（配方书中同组合并显示） */
    protected final String group;

    protected QuickCraftingRecipe(ResourceLocation id, ItemStack result, String group) {
        this.id = id;
        this.result = result;
        this.group = group;
    }

    /** 获取配方 id（非 Recipe 接口方法，便于程序化使用） */
    public ResourceLocation id() {
        return id;
    }

    /** 由子类实现：根据输入容器判定是否匹配 */
    @Override
    public abstract boolean matches(RecipeInput input, Level level);

    @Override
    public ItemStack assemble(RecipeInput input, HolderLookup.Provider registries) {
        return this.result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return this.result;
    }

    @Override
    public String getGroup() {
        return this.group;
    }

    @Override
    public boolean isSpecial() {
        return false;
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return NonNullList.create();
    }

    @Override
    public abstract RecipeSerializer<?> getSerializer();

    @Override
    public abstract RecipeType<?> getType();

    /**
     * 解析 {@link DataResult}，失败时抛出带上下文信息的 {@link IllegalStateException}。
     * 供子类 fromJson 解析成分 / 结果物品时统一使用。
     */
    protected static <X> X getOrThrow(DataResult<X> result, String context) {
        return result.result().orElseThrow(() -> new IllegalStateException(
                context + ": " + result.error().map(DataResult.Error::message).orElse("解析失败")));
    }
}
