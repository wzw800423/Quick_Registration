package com.wzw.quick_registration.api.crafting;

import com.wzw.quick_registration.api.QuickCraftingRecipeEntry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.function.Supplier;

/**
 * 自定义合成台方块实体。
 * <p>
 * 继承 {@link BaseContainerBlockEntity} 获得：容器接口实现、菜单提供者、
 * 锁/自定义名 NBT 持久化、数据组件隐式同步等能力。
 * <p>
 * 槽位数量 = {@link QuickCraftingRecipeEntry#slotCount()}（rows × cols），
 * 物品通过 {@link ContainerHelper} 持久化到 NBT。
 * <p>
 * {@link #createMenu} 创建 {@link QuickCraftingMenu}，服务端使用本实体作为合成网格容器；
 * 客户端由 {@link MenuType} 重建占位菜单。
 */
public class QuickCraftingBlockEntity extends BaseContainerBlockEntity {
    private final QuickCraftingRecipeEntry recipeEntry;
    private final MenuType<QuickCraftingMenu> menuType;
    private NonNullList<ItemStack> items;

    public QuickCraftingBlockEntity(BlockPos pos, BlockState state,
                                    QuickCraftingRecipeEntry recipeEntry,
                                    Supplier<BlockEntityType<QuickCraftingBlockEntity>> typeSupplier,
                                    Supplier<MenuType<QuickCraftingMenu>> menuTypeSupplier) {
        super(typeSupplier.get(), pos, state);
        this.recipeEntry = recipeEntry;
        this.menuType = menuTypeSupplier.get();
        this.items = NonNullList.withSize(recipeEntry.slotCount(), ItemStack.EMPTY);
    }

    public QuickCraftingRecipeEntry getRecipeEntry() {
        return recipeEntry;
    }

    public MenuType<QuickCraftingMenu> getMenuType() {
        return menuType;
    }

    @Override
    public int getContainerSize() {
        return recipeEntry.slotCount();
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return this.items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    protected Component getDefaultName() {
        // 复用方块自身的翻译键（如 block.mymod.machining_table）作为容器标题
        return Component.translatable(this.getBlockState().getBlock().getDescriptionId());
    }

    @Override
    protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
        return new QuickCraftingMenu(menuType, containerId, inventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, this.items, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.items = NonNullList.withSize(this.getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, this.items, registries);
    }
}
