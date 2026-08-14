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
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * 创造模式标签页（物品分类）快速构建器
 */
public class CreativeTabBuilder {
    private final QuickRegistrationAPI api;

    public CreativeTabBuilder(QuickRegistrationAPI api) {
        this.api = api;
    }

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
        return api.getCreativeTabs().register(name, () -> CreativeModeTab.builder()
                .title(title)
                .icon(iconSupplier)
                .displayItems((parameters, output) -> {
                    // 默认空
                })
                .build());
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
        return api.getCreativeTabs().register(name, () -> CreativeModeTab.builder()
                .title(title)
                .icon(iconSupplier)
                .displayItems((parameters, output) -> displayItemsConsumer.accept(output))
                .build());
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
        return register(
                name,
                Component.translatable(titleKey),
                () -> new ItemStack(iconItem.get())
        );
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
        CreativeModeTab.Builder builder = CreativeModeTab.builder()
                .title(title)
                .icon(iconSupplier);

        if (showSearchBar) {
            builder.withSearchBar();
        }
        if (!withLabelName) {
            builder.hideTitle();
        }

        builder.displayItems((parameters, output) -> displayItemsConsumer.accept(output));
        return api.getCreativeTabs().register(name, builder::build);
    }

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
