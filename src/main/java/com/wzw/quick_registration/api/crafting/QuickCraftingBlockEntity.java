package com.wzw.quick_registration.api.crafting;

import com.wzw.quick_registration.api.QuickCraftingRecipeEntry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import java.util.function.Supplier;

/**
 * 自定义合成台方块实体（支持流体槽）。
 * <p>
 * - 物品槽（rows × cols）：存于 {@link #items}（NBT 中 "Items"）；
 * - 流体槽（fluidTanks 个）：存于 {@link #fluidTanks}（NBT 中 "Fluids" ListTag），
 *   单个 tank 容量 = 8 buckets（=8000 mb），适合大多数 MEK 风格合成。
 * <p>
 * 流体通过 NeoForge Capability {@link IFluidHandler} 对外暴露，允许外部（管道、泵、储罐）
 * 直接推拉；GUI 侧由 Menu/Screen 根据槽位渲染（含流体条）。
 */
public class QuickCraftingBlockEntity extends BaseContainerBlockEntity {
    public static final int DEFAULT_TANK_CAPACITY_MB = 8 * 1000;

    private final QuickCraftingRecipeEntry recipeEntry;
    private final MenuType<QuickCraftingMenu> menuType;
    private NonNullList<ItemStack> items;
    /** COMBINED 模式：流体槽，每个 tank 容量 DEFAULT_TANK_CAPACITY_MB */
    private final FluidTank[] fluidTanks;

    public QuickCraftingBlockEntity(BlockPos pos, BlockState state,
                                    QuickCraftingRecipeEntry recipeEntry,
                                    Supplier<BlockEntityType<QuickCraftingBlockEntity>> typeSupplier,
                                    Supplier<MenuType<QuickCraftingMenu>> menuTypeSupplier) {
        super(typeSupplier.get(), pos, state);
        this.recipeEntry = recipeEntry;
        this.menuType = menuTypeSupplier.get();
        this.items = NonNullList.withSize(recipeEntry.slotCount(), ItemStack.EMPTY);
        int n = recipeEntry.fluidTanks();
        this.fluidTanks = new FluidTank[n];
        for (int i = 0; i < n; i++) {
            final int idx = i;
            this.fluidTanks[i] = new FluidTank(DEFAULT_TANK_CAPACITY_MB, fs -> true) {
                @Override protected void onContentsChanged() { setChanged(); }
                @Override public FluidStack drain(int maxDrain, FluidAction action) {
                    // 配方消耗时由 Menu 调用 drainForRecipe(index, amount, simulate)，避免直接 drain 破坏约束
                    return FluidStack.EMPTY;
                }
            };
        }
    }

    public QuickCraftingRecipeEntry getRecipeEntry() { return recipeEntry; }
    public MenuType<QuickCraftingMenu> getMenuType() { return menuType; }

    @Override public int getContainerSize() { return recipeEntry.slotCount(); }
    @Override protected NonNullList<ItemStack> getItems() { return this.items; }
    @Override protected void setItems(NonNullList<ItemStack> items) { this.items = items; }

    /** 返回流体输入槽总数（0 代表无流体功能） */
    public int getFluidTankCount() { return fluidTanks.length; }

    /** 返回第 index 个流体槽快照（只读视图，修改不会写回 tank） */
    public FluidStack getFluidInTank(int index) {
        if (index < 0 || index >= fluidTanks.length) return FluidStack.EMPTY;
        return fluidTanks[index].getFluidInTank(0);
    }

    /** 单个 tank 容量（mb） */
    public int getTankCapacity(int index) {
        if (index < 0 || index >= fluidTanks.length) return 0;
        return fluidTanks[index].getTankCapacity(0);
    }

    // ============================================================
    //  配方执行时使用：直接扣除第 idx 个 tank 的 mb，允许 simulate
    // ============================================================

    /**
     * 由合成菜单在取出配方结果时调用：按配方要求消耗 fluid mb。
     * @return 实际是否能执行该消耗（simulate=true 不执行，只返回可行性）
     */
    public boolean drainForRecipe(int tankIndex, int mb, IFluidHandler.FluidAction action) {
        if (tankIndex < 0 || tankIndex >= fluidTanks.length) return false;
        FluidTank tank = fluidTanks[tankIndex];
        FluidStack current = tank.getFluidInTank(0);
        if (current.getAmount() < mb) return false;
        tank.drain(mb, action);
        if (action.execute()) setChanged();
        return true;
    }

    // ============================================================
    //  外部流体交互（Capability）
    // ============================================================

    /**
     * 简易 IFluidHandler：所有外部注入统一路由到 {@link #fluidTanks}
     * （fill 时按「首个未满且同流体 / 首个空槽」优先级分配）。
     * 外部 drain（如管道抽走）被禁用——合成液应是单向输入的（保护配方侧扣除语义）。
     * 如需双向 tank，覆盖此方法或用单独的输出端口。
     */
    public IFluidHandler fluidHandler() {
        return fluidHandler;
    }

    private final IFluidHandler fluidHandler = new IFluidHandler() {
        @Override public int getTanks() { return fluidTanks.length; }
        @Override public FluidStack getFluidInTank(int tank) { return QuickCraftingBlockEntity.this.getFluidInTank(tank); }
        @Override public int getTankCapacity(int tank) { return QuickCraftingBlockEntity.this.getTankCapacity(tank); }
        @Override public boolean isFluidValid(int tank, FluidStack stack) {
            return tank >= 0 && tank < fluidTanks.length;
        }
        @Override public int fill(FluidStack resource, FluidAction action) {
            if (resource == null || resource.isEmpty() || fluidTanks.length == 0) return 0;
            // 先找同流体且未满的
            for (FluidTank t : fluidTanks) {
                FluidStack s = t.getFluidInTank(0);
                if (!s.isEmpty() && s.is(resource.getFluid())) {
                    int filled = t.fill(resource, action);
                    if (filled > 0) {
                        if (action.execute()) setChanged();
                        return filled;
                    }
                }
            }
            // 再找空的
            for (FluidTank t : fluidTanks) {
                if (t.getFluidInTank(0).isEmpty()) {
                    int filled = t.fill(resource, action);
                    if (filled > 0) {
                        if (action.execute()) setChanged();
                        return filled;
                    }
                }
            }
            return 0;
        }
        @Override public FluidStack drain(FluidStack resource, FluidAction action) { return FluidStack.EMPTY; }
        @Override public FluidStack drain(int maxDrain, FluidAction action) { return FluidStack.EMPTY; }
    };

    // ============================================================
    //  菜单 / GUI
    // ============================================================

    @Override
    protected Component getDefaultName() {
        return Component.translatable(this.getBlockState().getBlock().getDescriptionId());
    }

    @Override
    protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
        return new QuickCraftingMenu(menuType, containerId, inventory, this);
    }

    // ============================================================
    //  NBT 持久化
    // ============================================================

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, this.items, registries);
        if (fluidTanks.length > 0) {
            ListTag fluids = new ListTag();
            for (FluidTank tank : fluidTanks) {
                FluidStack fs = tank.getFluidInTank(0);
                CompoundTag t = new CompoundTag();
                if (!fs.isEmpty()) {
                    Tag raw = fs.save(registries, new CompoundTag());
                    if (raw instanceof CompoundTag compoundTag) {
                        t = compoundTag;
                    }
                }
                fluids.add(t);
            }
            tag.put("Fluids", fluids);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.items = NonNullList.withSize(this.getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, this.items, registries);
        if (fluidTanks.length > 0 && tag.contains("Fluids", 9)) {
            ListTag fluids = tag.getList("Fluids", 10);
            for (int i = 0; i < Math.min(fluids.size(), fluidTanks.length); i++) {
                FluidStack fs = FluidStack.parseOptional(registries, fluids.getCompound(i));
                fluidTanks[i].setFluid(fs);
            }
        }
    }
}
