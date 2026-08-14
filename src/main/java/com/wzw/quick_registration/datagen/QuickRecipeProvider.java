package com.wzw.quick_registration.datagen;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;

import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * 快速配方生成器
 *
 * 支持的配方类型：
 * - 有序合成（Shaped）
 * - 无序合成（Shapeless）
 * - 烧炼（Smelting / Blasting / Smoking / Campfire）
 * - 切石（Stonecutting）
 *
 * 使用示例：
 * <pre>
 * DataGenHelper.create(event, MOD_ID)
 *     .recipes(recipes -> {
 *         // 有序合成
 *         recipes.shaped("ruby_sword", ModItems.RUBY_SWORD.get())
 *             .pattern("R")
 *             .pattern("R")
 *             .pattern("S")
 *             .define('R', ModItems.RUBY.get())
 *             .define('S', Items.STICK)
 *             .unlockedBy("has_ruby", ModItems.RUBY.get())
 *             .save();
 *
 *         // 无序合成
 *         recipes.shapeless("ruby", ModItems.RUBY.get(), 9)
 *             .requires(ModBlocks.RUBY_BLOCK.get())
 *             .unlockedBy("has_ruby_block", ModBlocks.RUBY_BLOCK.get())
 *             .save();
 *
 *         // 烧炼
 *         recipes.smelting("ruby_from_ore", ModItems.RUBY.get())
 *             .ingredient(ModBlocks.RUBY_ORE.get())
 *             .experience(0.7F)
 *             .cookingTime(200)
 *             .save();
 *     });
 * </pre>
 */
public class QuickRecipeProvider extends RecipeProvider {

    private final Consumer<RecipeContext> config;

    public QuickRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries,
                               Consumer<RecipeContext> config) {
        super(output, registries);
        this.config = config;
    }

    @Override
    protected void buildRecipes(RecipeOutput output) {
        RecipeContext ctx = new RecipeContext(output);
        config.accept(ctx);
    }

    // ============================================================
    // RecipeContext - 配方构建上下文
    // ============================================================

    public class RecipeContext {
        private final RecipeOutput output;

        public RecipeContext(RecipeOutput output) {
            this.output = output;
        }

        // ───────── 有序合成（Shaped）─────────

        /**
         * 有序合成（分类默认 MISC）
         * @param name 配方文件名（如 "ruby_sword" 或 "mymod:ruby_sword"）
         * @param result 结果物品
         */
        public ShapedBuilder shaped(String name, ItemLike result) {
            return shaped(name, result, 1);
        }

        /**
         * 有序合成（分类默认 MISC）
         * @param name 配方文件名
         * @param result 结果物品
         * @param count 产出数量
         */
        public ShapedBuilder shaped(String name, ItemLike result, int count) {
            return new ShapedBuilder(name, RecipeCategory.MISC, result, count, output);
        }

        /**
         * 有序合成（指定分类）
         * @param name 配方文件名
         * @param category 配方分类（影响配方书中的显示位置）
         * @param result 结果物品
         * @param count 产出数量
         */
        public ShapedBuilder shaped(String name, RecipeCategory category, ItemLike result, int count) {
            return new ShapedBuilder(name, category, result, count, output);
        }

        // ───────── 无序合成（Shapeless）─────────

        /**
         * 无序合成（分类默认 MISC）
         * @param name 配方文件名
         * @param result 结果物品
         */
        public ShapelessBuilder shapeless(String name, ItemLike result) {
            return shapeless(name, result, 1);
        }

        /**
         * 无序合成（分类默认 MISC）
         * @param name 配方文件名
         * @param result 结果物品
         * @param count 产出数量
         */
        public ShapelessBuilder shapeless(String name, ItemLike result, int count) {
            return new ShapelessBuilder(name, RecipeCategory.MISC, result, count, output);
        }

        /**
         * 无序合成（指定分类）
         */
        public ShapelessBuilder shapeless(String name, RecipeCategory category, ItemLike result, int count) {
            return new ShapelessBuilder(name, category, result, count, output);
        }

        // ───────── 烧炼（Smelting / Blasting / Smoking / Campfire）─────────

        /**
         * 熔炉烧炼（默认 200 ticks = 10秒）
         */
        public CookingBuilder smelting(String name, ItemLike result) {
            return new CookingBuilder(name, result, CookingBuilder.Type.SMELTING, output);
        }

        /**
         * 高炉烧炼（默认 100 ticks = 5秒，仅矿物/金属）
         */
        public CookingBuilder blasting(String name, ItemLike result) {
            return new CookingBuilder(name, result, CookingBuilder.Type.BLASTING, output);
        }

        /**
         * 烟熏炉烧炼（默认 100 ticks = 5秒，仅食物）
         */
        public CookingBuilder smoking(String name, ItemLike result) {
            return new CookingBuilder(name, result, CookingBuilder.Type.SMOKING, output);
        }

        /**
         * 营火烹饪（默认 600 ticks = 30秒，仅食物）
         */
        public CookingBuilder campfire(String name, ItemLike result) {
            return new CookingBuilder(name, result, CookingBuilder.Type.CAMPFIRE, output);
        }

        // ───────── 切石（Stonecutting）─────────

        /**
         * 切石机配方
         * @param name 配方文件名
         * @param result 结果物品
         */
        public StonecuttingBuilder stonecutting(String name, ItemLike result) {
            return stonecutting(name, result, 1);
        }

        /**
         * 切石机配方
         * @param name 配方文件名
         * @param result 结果物品
         * @param count 产出数量
         */
        public StonecuttingBuilder stonecutting(String name, ItemLike result, int count) {
            return new StonecuttingBuilder(name, result, count, output);
        }
    }

    // ============================================================
    // 有序合成构建器
    // ============================================================

    public class ShapedBuilder {
        private final String name;
        private final RecipeOutput output;
        private final net.minecraft.data.recipes.ShapedRecipeBuilder builder;

        public ShapedBuilder(String name, RecipeCategory category, ItemLike result, int count, RecipeOutput output) {
            this.name = name;
            this.output = output;
            this.builder = net.minecraft.data.recipes.ShapedRecipeBuilder.shaped(category, result, count);
        }

        public ShapedBuilder pattern(String pattern) {
            builder.pattern(pattern);
            return this;
        }

        public ShapedBuilder define(char key, ItemLike item) {
            builder.define(key, item);
            return this;
        }

        public ShapedBuilder define(char key, Ingredient ingredient) {
            builder.define(key, ingredient);
            return this;
        }

        public ShapedBuilder define(char key, net.minecraft.tags.TagKey<Item> tag) {
            builder.define(key, tag);
            return this;
        }

        /** 解锁条件：玩家获得某物品 */
        public ShapedBuilder unlockedBy(String name, ItemLike item) {
            builder.unlockedBy(name, has(item));
            return this;
        }

        /** 分组（配方书中同组合并显示） */
        public ShapedBuilder group(String group) {
            builder.group(group);
            return this;
        }

        public void save() {
            builder.save(output, ResourceLocation.parse(name));
        }
    }

    // ============================================================
    // 无序合成构建器
    // ============================================================

    public class ShapelessBuilder {
        private final String name;
        private final RecipeOutput output;
        private final net.minecraft.data.recipes.ShapelessRecipeBuilder builder;

        public ShapelessBuilder(String name, RecipeCategory category, ItemLike result, int count, RecipeOutput output) {
            this.name = name;
            this.output = output;
            this.builder = net.minecraft.data.recipes.ShapelessRecipeBuilder.shapeless(category, result, count);
        }

        public ShapelessBuilder requires(ItemLike item) {
            builder.requires(item);
            return this;
        }

        public ShapelessBuilder requires(ItemLike item, int count) {
            builder.requires(item, count);
            return this;
        }

        public ShapelessBuilder requires(Ingredient ingredient) {
            builder.requires(ingredient);
            return this;
        }

        public ShapelessBuilder requires(net.minecraft.tags.TagKey<Item> tag) {
            builder.requires(tag);
            return this;
        }

        /** 解锁条件：玩家获得某物品 */
        public ShapelessBuilder unlockedBy(String name, ItemLike item) {
            builder.unlockedBy(name, has(item));
            return this;
        }

        /** 分组 */
        public ShapelessBuilder group(String group) {
            builder.group(group);
            return this;
        }

        public void save() {
            builder.save(output, ResourceLocation.parse(name));
        }
    }

    // ============================================================
    // 烧炼构建器
    // ============================================================

    public class CookingBuilder {
        private final String name;
        private final RecipeOutput output;
        private final Type type;
        private final ItemLike result;
        private Ingredient ingredient;
        private float experience = 0.1F;
        private int cookingTime = -1;
        private RecipeCategory category = RecipeCategory.MISC;

        public enum Type {
            SMELTING(200),
            BLASTING(100),
            SMOKING(100),
            CAMPFIRE(600);

            public final int defaultTime;

            Type(int defaultTime) {
                this.defaultTime = defaultTime;
            }
        }

        public CookingBuilder(String name, ItemLike result, Type type, RecipeOutput output) {
            this.name = name;
            this.result = result;
            this.type = type;
            this.output = output;
        }

        public CookingBuilder ingredient(ItemLike item) {
            this.ingredient = Ingredient.of(item);
            return this;
        }

        public CookingBuilder ingredient(Ingredient ing) {
            this.ingredient = ing;
            return this;
        }

        public CookingBuilder ingredient(net.minecraft.tags.TagKey<Item> tag) {
            this.ingredient = Ingredient.of(tag);
            return this;
        }

        public CookingBuilder experience(float exp) {
            this.experience = exp;
            return this;
        }

        public CookingBuilder cookingTime(int ticks) {
            this.cookingTime = ticks;
            return this;
        }

        public CookingBuilder category(RecipeCategory cat) {
            this.category = cat;
            return this;
        }

        public void save() {
            int time = cookingTime > 0 ? cookingTime : type.defaultTime;

            switch (type) {
                case SMELTING -> net.minecraft.data.recipes.SimpleCookingRecipeBuilder.smelting(
                        ingredient, category, result, experience, time)
                        .unlockedBy("has_ingredient", has(ingredient.getItems()[0].getItem()))
                        .save(output, ResourceLocation.parse(name));
                case BLASTING -> net.minecraft.data.recipes.SimpleCookingRecipeBuilder.blasting(
                        ingredient, category, result, experience, time)
                        .unlockedBy("has_ingredient", has(ingredient.getItems()[0].getItem()))
                        .save(output, ResourceLocation.parse(name));
                case SMOKING -> net.minecraft.data.recipes.SimpleCookingRecipeBuilder.smoking(
                        ingredient, category, result, experience, time)
                        .unlockedBy("has_ingredient", has(ingredient.getItems()[0].getItem()))
                        .save(output, ResourceLocation.parse(name));
                case CAMPFIRE -> net.minecraft.data.recipes.SimpleCookingRecipeBuilder.campfireCooking(
                        ingredient, category, result, experience, time)
                        .unlockedBy("has_ingredient", has(ingredient.getItems()[0].getItem()))
                        .save(output, ResourceLocation.parse(name));
            }
        }
    }

    // ============================================================
    // 切石构建器
    // ============================================================

    public class StonecuttingBuilder {
        private final String name;
        private final RecipeOutput output;
        private final ItemLike result;
        private final int count;
        private Ingredient ingredient;
        private RecipeCategory category = RecipeCategory.BUILDING_BLOCKS;

        public StonecuttingBuilder(String name, ItemLike result, int count, RecipeOutput output) {
            this.name = name;
            this.result = result;
            this.count = count;
            this.output = output;
        }

        public StonecuttingBuilder from(ItemLike item) {
            this.ingredient = Ingredient.of(item);
            return this;
        }

        public StonecuttingBuilder from(Ingredient ing) {
            this.ingredient = ing;
            return this;
        }

        public StonecuttingBuilder from(net.minecraft.tags.TagKey<Item> tag) {
            this.ingredient = Ingredient.of(tag);
            return this;
        }

        public StonecuttingBuilder category(RecipeCategory cat) {
            this.category = cat;
            return this;
        }

        public void save() {
            net.minecraft.data.recipes.SingleItemRecipeBuilder.stonecutting(ingredient, category, result, count)
                    .unlockedBy("has_ingredient", has(ingredient.getItems()[0].getItem()))
                    .save(output, ResourceLocation.parse(name));
        }
    }
}
