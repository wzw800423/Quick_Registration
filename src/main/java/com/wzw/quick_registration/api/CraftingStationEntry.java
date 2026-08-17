package com.wzw.quick_registration.api;

import com.wzw.quick_registration.api.crafting.QuickCraftingBlock;
import com.wzw.quick_registration.api.crafting.QuickCraftingBlockEntity;
import com.wzw.quick_registration.api.crafting.QuickCraftingMenu;
import com.wzw.quick_registration.api.gui.CraftingStationScreenProvider;
import com.wzw.quick_registration.api.gui.GuiStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * 自定义合成台方块注册结果。
 * <p>
 * 不可变记录类，持有合成台方块的 4 个 {@link DeferredHolder}
 * （方块、方块物品、方块实体类型、菜单类型）、关联的
 * {@link QuickCraftingRecipeEntry}（定义网格尺寸与配方类型），
 * 以及 GUI 自动注册所需的风格 / 背景纹理 / 自定义 Screen 工厂。
 * <p>
 * 由 {@link CraftingStationBuilder#register()} 创建。
 *
 * <pre>{@code
 * public static final CraftingStationEntry STATION = REG.craftingStationBuilder()
 *     .id("machining_table")
 *     .recipe(MachiningRecipes.MACHINING)
 *     .guiStyle(GuiStyle.GRID_3X2)
 *     .register();
 * }</pre>
 */
public record CraftingStationEntry(
        DeferredBlock<QuickCraftingBlock> block,
        DeferredItem<BlockItem> blockItem,
        DeferredHolder<BlockEntityType<?>, BlockEntityType<QuickCraftingBlockEntity>> blockEntityType,
        DeferredHolder<MenuType<?>, MenuType<QuickCraftingMenu>> menuType,
        QuickCraftingRecipeEntry recipeEntry,
        GuiStyle guiStyle,
        ResourceLocation background,
        CraftingStationScreenProvider<QuickCraftingMenu, ?> screenProvider,
        Component title
) {
    /** 获取已注册的合成台方块实例（注册完成后可调用） */
    public QuickCraftingBlock getBlock() {
        return block.get();
    }

    /** 获取已注册的方块物品实例（注册完成后可调用） */
    public BlockItem getBlockItem() {
        return blockItem.get();
    }

    /** 获取已注册的方块实体类型实例（注册完成后可调用） */
    public BlockEntityType<QuickCraftingBlockEntity> getBlockEntityType() {
        return blockEntityType.get();
    }

    /** 获取已注册的菜单类型实例（注册完成后可调用） */
    public MenuType<QuickCraftingMenu> getMenuType() {
        return menuType.get();
    }
}
