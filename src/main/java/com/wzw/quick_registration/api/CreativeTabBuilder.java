package com.wzw.quick_registration.api;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * 创造模式标签页（物品分类）快速构建器
 * <p>
 * 用法一：传统显式参数注册
 * <pre>{@code REG.creativeTabBuilder().register("main", title, icon, output -> {...})}</pre>
 * <p>
 * 用法二：流式链式（推荐，与用户习惯的 TABS 风格一致）
 * <pre>{@code
 * public static final CreativeTabBuilder TABS = REG.tabs();
 * public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS
 *         .name("main")
 *         .title(Component.translatable("itemGroup.mymod.main"))
 *         .icon(() -> new ItemStack(ModItems.RUBY.get()))
 *         .displayItems((params, output) -> {
 *             output.accept(ModItems.RUBY.get());
 *             output.accept(ModBlocks.RUBY_BLOCK.get());
 *         })
 *         .register();
 * }</pre>
 */
public class CreativeTabBuilder {
    private final QuickRegistrationAPI api;

    public CreativeTabBuilder(QuickRegistrationAPI api) {
        this.api = api;
    }

    // ============================================================
    //  流式链式入口：name() → FluentTabBuilder
    // ============================================================

    /**
     * 流式链式构建入口：指定标签页注册名，并返回状态化的构建器。
     * 每次调用都会创建一个新的 FluentTabBuilder，支持在同一个 CreativeTabBuilder
     * 上连续创建多个标签页（无状态冲突）。
     *
     * @param name 标签页的注册名（最终资源路径为 {@code <modid>:<name>}）
     * @return 可继续链式配置的 {@link FluentTabBuilder}
     */
    public FluentTabBuilder name(String name) {
        if (name == null || name.isEmpty()) {
            throw new IllegalArgumentException("CreativeModeTab name 不能为空");
        }
        return new FluentTabBuilder(api, name);
    }

    /**
     * 状态化、流式的 CreativeModeTab 构建器。
     * 通过 {@link CreativeTabBuilder#name(String)} 创建，配置完成后调用
     * {@link #register()} 完成注册并返回 {@link DeferredHolder}。
     */
    public static final class FluentTabBuilder {
        private final QuickRegistrationAPI api;
        private final String name;

        private Component title;
        private Supplier<ItemStack> icon;
        private CreativeModeTab.DisplayItemsGenerator displayItems;
        private boolean withSearchBar;
        private boolean hideTitle;

        FluentTabBuilder(QuickRegistrationAPI api, String name) {
            this.api = api;
            this.name = name;
            this.displayItems = (p, o) -> { /* 默认空 */ };
        }

        /**
         * 设置标签页标题组件。
         */
        public FluentTabBuilder title(Component title) {
            this.title = title;
            return this;
        }

        /**
         * 设置标签页标题（翻译键便捷重载）。
         */
        public FluentTabBuilder title(String translationKey) {
            return title(Component.translatable(translationKey));
        }

        /**
         * 设置图标 Supplier（直接返回 ItemStack）。
         */
        public FluentTabBuilder icon(Supplier<ItemStack> iconSupplier) {
            this.icon = iconSupplier;
            return this;
        }

        /**
         * 设置图标（基于 Item 便捷重载，内部自动 new ItemStack）。
         */
        public FluentTabBuilder iconItem(Supplier<? extends Item> itemSupplier) {
            return icon(() -> new ItemStack(itemSupplier.get()));
        }

        /**
         * 设置图标（基于 Block 便捷重载）。
         */
        public FluentTabBuilder iconBlock(Supplier<? extends Block> blockSupplier) {
            return icon(() -> new ItemStack(blockSupplier.get()));
        }

        /**
         * 设置标签页显示物品，与原版 CreativeModeTab.Builder#displayItems 签名一致（带 parameters）。
         */
        public FluentTabBuilder displayItems(CreativeModeTab.DisplayItemsGenerator displayItems) {
            this.displayItems = displayItems;
            return this;
        }

        /**
         * 设置标签页显示物品（便捷重载：忽略 parameters，只拿 Output）。
         */
        public FluentTabBuilder displayItems(Consumer<CreativeModeTab.Output> displayItemsConsumer) {
            this.displayItems = (params, output) -> displayItemsConsumer.accept(output);
            return this;
        }

        /**
         * 设置标签页显示物品（BiConsumer 版本，用于跨 API 兼容）。
         */
        public FluentTabBuilder displayItems(
                BiConsumer<CreativeModeTab.ItemDisplayParameters, CreativeModeTab.Output> displayItemsConsumer
        ) {
            this.displayItems = displayItemsConsumer::accept;
            return this;
        }

        /**
         * 开启搜索栏（原版 {@code CreativeModeTab.Builder#withSearchBar()}）。
         */
        public FluentTabBuilder withSearchBar() {
            this.withSearchBar = true;
            return this;
        }

        /**
         * 隐藏顶部标题（原版 {@code CreativeModeTab.Builder#hideTitle()}）。
         */
        public FluentTabBuilder hideTitle() {
            this.hideTitle = true;
            return this;
        }

        /**
         * 终止链式配置，实际注册到 {@code DeferredRegister<CreativeModeTab>}。
         *
         * @return 注册后的 DeferredHolder 句柄，可用于引用
         * @throws IllegalStateException title / icon 未设置
         */
        public DeferredHolder<CreativeModeTab, CreativeModeTab> register() {
            if (title == null) {
                throw new IllegalStateException("必须调用 .title(Component) 或 .title(String key) 设置标签页标题");
            }
            if (icon == null) {
                throw new IllegalStateException("必须调用 .icon() / .iconItem() / .iconBlock() 设置图标");
            }

            CreativeModeTab.Builder builder = CreativeModeTab.builder()
                    .title(title)
                    .icon(icon);
            if (withSearchBar) {
                builder.withSearchBar();
            }
            if (hideTitle) {
                builder.hideTitle();
            }
            builder.displayItems(displayItems);

            return api.getCreativeTabs().register(name, builder::build);
        }
    }

    // ============================================================
    //  传统显式参数注册（保留旧 API，向后兼容）
    // ============================================================

    /**
     * 注册简单创造模式标签页（带图标和标题）
     * @param name 标签页ID
     * @param title 显示标题（文字）
     * @param iconSupplier 图标提供者
     */
    public DeferredHolder<CreativeModeTab, CreativeModeTab> register(
            String name,
            Component title,
            Supplier<ItemStack> iconSupplier
    ) {
        return name(name).title(title).icon(iconSupplier).register();
    }

    /**
     * 注册创造模式标签页，带自定义显示内容
     * @param displayItemsConsumer 消费者，用于向标签页添加物品
     */
    public DeferredHolder<CreativeModeTab, CreativeModeTab> register(
            String name,
            Component title,
            Supplier<ItemStack> iconSupplier,
            Consumer<CreativeModeTab.Output> displayItemsConsumer
    ) {
        return name(name).title(title).icon(iconSupplier).displayItems(displayItemsConsumer).register();
    }

    /**
     * 注册创造模式标签页，显示指定物品列表（便捷方式）
     * @param items 要显示的物品（可以是 DeferredItem、Item 或 Supplier<ItemStack>）
     */
    @SafeVarargs
    public final DeferredHolder<CreativeModeTab, CreativeModeTab> registerWithItems(
            String name,
            Component title,
            Supplier<ItemStack> iconSupplier,
            Supplier<? extends Item>... items
    ) {
        List<Supplier<? extends Item>> itemList = Arrays.asList(items);
        return register(name, title, iconSupplier, output -> {
            for (Supplier<? extends Item> itemSupplier : itemList) {
                output.accept(itemSupplier.get());
            }
        });
    }

    /**
     * 使用便捷方法：通过 Block/Item 作为图标创建标签页
     */
    public DeferredHolder<CreativeModeTab, CreativeModeTab> register(
            String name,
            String titleKey,
            Supplier<? extends Item> iconItem
    ) {
        return name(name).title(titleKey).iconItem(iconItem).register();
    }

    /**
     * 注册标签页，带详细配置：显示搜索栏、是否隐藏、排序等
     * @param showSearchBar 是否显示搜索栏（宽度为搜索栏大小，单位：像素）
     * @param withLabelName 是否在顶部显示标签名称
     */
    public DeferredHolder<CreativeModeTab, CreativeModeTab> registerAdvanced(
            String name,
            Component title,
            Supplier<ItemStack> iconSupplier,
            boolean showSearchBar,
            boolean withLabelName,
            Consumer<CreativeModeTab.Output> displayItemsConsumer
    ) {
        FluentTabBuilder fb = name(name).title(title).icon(iconSupplier).displayItems(displayItemsConsumer);
        if (showSearchBar) fb.withSearchBar();
        if (!withLabelName) fb.hideTitle();
        return fb.register();
    }

    // ============================================================
    //  静态工具集合方法
    // ============================================================

    /**
     * 工具类：收集物品到输出（用于在事件中动态添加，避免注册时立即获取）
     */
    public static void acceptItems(CreativeModeTab.Output output, DeferredItem<?>... items) {
        for (DeferredItem<?> item : items) {
            output.accept(item.get());
        }
    }

    public static void acceptBlocks(CreativeModeTab.Output output, DeferredHolder<Block, ? extends Block>... blocks) {
        for (DeferredHolder<Block, ? extends Block> block : blocks) {
            output.accept(block.get());
        }
    }

    /**
     * 创建收集器类，用于延迟收集物品，最后批量添加到标签页
     */
    public static class ItemCollector {
        private final List<Supplier<ItemStack>> items = new ArrayList<>();

        public ItemCollector add(DeferredItem<?> item) {
            items.add(() -> new ItemStack(item.get()));
            return this;
        }

        public ItemCollector add(Supplier<Item> itemSupplier) {
            items.add(() -> new ItemStack(itemSupplier.get()));
            return this;
        }

        public ItemCollector add(Block block) {
            items.add(() -> new ItemStack(block));
            return this;
        }

        public ItemCollector add(Item item) {
            items.add(() -> new ItemStack(item));
            return this;
        }

        public ItemCollector add(ItemStack stack) {
            items.add(() -> stack);
            return this;
        }

        public void outputTo(CreativeModeTab.Output output) {
            for (Supplier<ItemStack> itemSupplier : items) {
                output.accept(itemSupplier.get());
            }
        }
    }
}
