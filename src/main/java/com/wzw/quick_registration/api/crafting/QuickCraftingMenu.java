package com.wzw.quick_registration.api.crafting;

import com.wzw.quick_registration.api.QuickCraftingRecipeEntry;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.level.Level;

import java.util.Optional;

/**
 * 自定义合成台菜单。
 * <p>
 * 槽位布局（按索引）：
 * <ol>
 *   <li>索引 0：结果槽（{@link QuickResultSlot}）</li>
 *   <li>索引 1 .. slotCount：合成网格（{@link CraftingGridSlot}，rows × cols）</li>
 *   <li>索引 slotCount+1 .. slotCount+27：玩家主背包（3×9）</li>
 *   <li>索引 slotCount+28 .. slotCount+36：玩家快捷栏（9）</li>
 * </ol>
 * <p>
 * 服务端使用方块实体作为合成网格容器（物品持久化）；客户端通过
 * {@link #clientMenu} 用占位 {@link SimpleContainer} 重建菜单，
 * 由服务端同步槽内容与结果。
 * <p>
 * 结果合成仅在服务端进行：{@link #slotsChanged} 监听网格变化，
 * 调用 {@link net.minecraft.world.item.crafting.RecipeManager#getRecipeFor}
 * 查找匹配配方并写入结果槽，再通过 {@link ClientboundContainerSetSlotPacket} 下发。
 */
public class QuickCraftingMenu extends AbstractContainerMenu {
    public static final int RESULT_SLOT = 0;

    private final QuickCraftingRecipeEntry recipeEntry;
    /** 合成网格容器：服务端为方块实体；客户端为占位 SimpleContainer */
    private final Container craftGrid;
    /** 结果容器（单槽） */
    private final ResultContainer resultSlots;
    private final ContainerLevelAccess access;
    private final Player player;
    /** 可重用的 RecipeInput 包装：避免 slotsChanged 热路径中每次分配新对象 */
    private final GridRecipeInput reusableInput;

    // 玩家背包索引边界（quickMoveStack 使用）
    private final int gridStart;
    private final int gridEnd;
    private final int invStart;
    private final int hotbarStart;
    private final int hotbarEnd;

    /**
     * 服务端构造：使用方块实体作为合成网格容器。
     */
    public QuickCraftingMenu(MenuType<QuickCraftingMenu> menuType, int containerId, Inventory inventory,
                             QuickCraftingBlockEntity blockEntity) {
        super(menuType, containerId);
        this.recipeEntry = blockEntity.getRecipeEntry();
        this.craftGrid = blockEntity;
        this.resultSlots = new ResultContainer();
        this.access = ContainerLevelAccess.create(blockEntity.getLevel(), blockEntity.getBlockPos());
        this.player = inventory.player;
        this.gridStart = 1;
        this.gridEnd = 1 + recipeEntry.slotCount();
        this.invStart = gridEnd;
        this.hotbarStart = invStart + 27;
        this.hotbarEnd = hotbarStart + 9;
        this.reusableInput = new GridRecipeInput(this.craftGrid);
        addSlots(inventory);
    }

    /**
     * 客户端构造入口：使用占位容器重建菜单，由 {@link MenuType} 的 MenuSupplier 调用。
     */
    public static QuickCraftingMenu clientMenu(MenuType<QuickCraftingMenu> menuType, int containerId,
                                               Inventory inventory, QuickCraftingRecipeEntry recipeEntry) {
        return new QuickCraftingMenu(menuType, containerId, inventory, recipeEntry,
                new SimpleContainer(recipeEntry.slotCount()), ContainerLevelAccess.NULL);
    }

    /**
     * 内部通用构造：供客户端路径使用。
     */
    private QuickCraftingMenu(MenuType<QuickCraftingMenu> menuType, int containerId, Inventory inventory,
                             QuickCraftingRecipeEntry recipeEntry, Container craftGrid, ContainerLevelAccess access) {
        super(menuType, containerId);
        this.recipeEntry = recipeEntry;
        this.craftGrid = craftGrid;
        this.resultSlots = new ResultContainer();
        this.access = access;
        this.player = inventory.player;
        this.gridStart = 1;
        this.gridEnd = 1 + recipeEntry.slotCount();
        this.invStart = gridEnd;
        this.hotbarStart = invStart + 27;
        this.hotbarEnd = hotbarStart + 9;
        this.reusableInput = new GridRecipeInput(this.craftGrid);
        addSlots(inventory);
    }

    /** 添加所有槽位 */
    private void addSlots(Inventory inventory) {
        int rows = recipeEntry.rows();
        int cols = recipeEntry.cols();
        int gridStartX = 8;
        int gridStartY = 17;

        // 1. 结果槽（索引 0）
        int resultX = gridStartX + cols * 18 + 14;
        int resultY = gridStartY + Math.max(0, (rows - 1) * 18) / 2;
        this.addSlot(new QuickResultSlot(this.player, this.craftGrid, this.resultSlots, resultX, resultY));

        // 2. 合成网格槽（索引 1 .. slotCount）
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                this.addSlot(new CraftingGridSlot(this.craftGrid, c + r * cols,
                        gridStartX + c * 18, gridStartY + r * 18));
            }
        }

        // 3. 玩家主背包（3×9）
        int playerInvY = gridStartY + rows * 18 + 14;
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
                this.addSlot(new Slot(inventory, c + r * 9 + 9, gridStartX + c * 18, playerInvY + r * 18));
            }
        }

        // 4. 玩家快捷栏（9）
        for (int c = 0; c < 9; c++) {
            this.addSlot(new Slot(inventory, c, gridStartX + c * 18, playerInvY + 58));
        }
    }

    /**
     * 合成网格变化时重新计算结果（仅服务端）。
     */
    @Override
    public void slotsChanged(Container container) {
        this.access.execute((level, pos) -> {
            if (!level.isClientSide) {
                ServerPlayer serverPlayer = (ServerPlayer) this.player;
                ItemStack result = ItemStack.EMPTY;
                // 重用预构造的 RecipeInput 包装，避免每次点击分配新对象
                Optional<RecipeHolder<QuickCraftingRecipe>> recipe = level.getRecipeManager()
                        .getRecipeFor(recipeEntry.recipeType(), this.reusableInput, level);
                if (recipe.isPresent()) {
                    ItemStack assembled = recipe.get().value().assemble(this.reusableInput, level.registryAccess());
                    if (assembled.isItemEnabled(level.enabledFeatures())) {
                        result = assembled;
                        this.resultSlots.setRecipeUsed(recipe.get());
                    }
                }
                this.resultSlots.setItem(0, result);
                this.setRemoteSlot(RESULT_SLOT, result);
                serverPlayer.connection.send(new ClientboundContainerSetSlotPacket(
                        this.containerId, this.incrementStateId(), RESULT_SLOT, result));
            }
        });
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack original = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            original = stack.copy();
            if (index == RESULT_SLOT) {
                // 结果槽 → 玩家背包
                if (!this.moveItemStackTo(stack, this.invStart, this.hotbarEnd, true)) {
                    return ItemStack.EMPTY;
                }
                slot.onQuickCraft(stack, original);
            } else if (index >= this.invStart && index < this.hotbarEnd) {
                // 玩家背包 → 合成网格；网格满则在主背包/快捷栏间转移
                if (!this.moveItemStackTo(stack, this.gridStart, this.gridEnd, false)) {
                    if (index < this.hotbarStart) {
                        if (!this.moveItemStackTo(stack, this.hotbarStart, this.hotbarEnd, false)) {
                            return ItemStack.EMPTY;
                        }
                    } else if (!this.moveItemStackTo(stack, this.invStart, this.hotbarStart, false)) {
                        return ItemStack.EMPTY;
                    }
                }
            } else if (!this.moveItemStackTo(stack, this.invStart, this.hotbarEnd, false)) {
                // 合成网格 → 玩家背包
                return ItemStack.EMPTY;
            }

            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }

            if (stack.getCount() == original.getCount()) {
                return ItemStack.EMPTY;
            }

            slot.onTake(player, stack);
            if (index == RESULT_SLOT) {
                player.drop(stack, false);
            }
        }
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        // 客户端 access 为 NULL，evaluate 直接返回 true；服务端校验方块类型与距离
        return this.access.evaluate((level, pos) ->
                level.getBlockState(pos).getBlock() instanceof QuickCraftingBlock
                        && player.canInteractWithBlock(pos, 4.0), true);
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        // 结果槽不可作为 shift-click 目标
        return slot.container != this.resultSlots && super.canTakeItemForPickAll(stack, slot);
    }

    public Container getCraftGrid() {
        return this.craftGrid;
    }

    public ResultContainer getResultSlots() {
        return this.resultSlots;
    }

    public QuickCraftingRecipeEntry getRecipeEntry() {
        return this.recipeEntry;
    }

    // ============================================================
    // 自定义槽位
    // ============================================================

    /**
     * 合成网格槽：物品变化时触发 {@link QuickCraftingMenu#slotsChanged} 重新计算结果。
     */
    private final class CraftingGridSlot extends Slot {
        CraftingGridSlot(Container container, int index, int xPosition, int yPosition) {
            super(container, index, xPosition, yPosition);
        }

        @Override
        public void setChanged() {
            super.setChanged();
            QuickCraftingMenu.this.slotsChanged(this.container);
        }
    }

    /**
     * 结果槽：取出时消耗每个合成槽 1 个物品，并触发结果重算与成就。
     */
    private final class QuickResultSlot extends Slot {
        private final Player player;
        private int removeCount;

        QuickResultSlot(Player player, Container craftGrid, ResultContainer result, int xPosition, int yPosition) {
            super(result, 0, xPosition, yPosition);
            this.player = player;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public ItemStack remove(int amount) {
            if (this.hasItem()) {
                this.removeCount += Math.min(amount, this.getItem().getCount());
            }
            return super.remove(amount);
        }

        @Override
        protected void onQuickCraft(ItemStack stack, int amount) {
            this.removeCount += amount;
            this.checkTakeAchievements(stack);
        }

        @Override
        protected void checkTakeAchievements(ItemStack stack) {
            if (this.removeCount > 0) {
                stack.onCraftedBy(this.player.level(), this.player, this.removeCount);
                net.neoforged.neoforge.event.EventHooks.firePlayerCraftingEvent(this.player, stack, QuickCraftingMenu.this.craftGrid);
            }
            this.removeCount = 0;
        }

        @Override
        public void onTake(Player player, ItemStack stack) {
            this.checkTakeAchievements(stack);
            // 消耗每个合成槽 1 个物品（配方匹配的网格中空槽会被跳过）
            for (int i = 0; i < QuickCraftingMenu.this.craftGrid.getContainerSize(); i++) {
                ItemStack slotStack = QuickCraftingMenu.this.craftGrid.getItem(i);
                if (!slotStack.isEmpty()) {
                    QuickCraftingMenu.this.craftGrid.removeItem(i, 1);
                }
            }
            // 重新计算结果（可能仍能合成）
            QuickCraftingMenu.this.slotsChanged(QuickCraftingMenu.this.craftGrid);
        }

        @Override
        public boolean isFake() {
            return true;
        }
    }

    /**
     * 简单的 {@link RecipeInput} 适配器：将合成网格容器包装为配方输入。
     */
    private static final class GridRecipeInput implements RecipeInput {
        private final Container container;

        GridRecipeInput(Container container) {
            this.container = container;
        }

        @Override
        public ItemStack getItem(int index) {
            return this.container.getItem(index);
        }

        @Override
        public int size() {
            return this.container.getContainerSize();
        }
    }
}
