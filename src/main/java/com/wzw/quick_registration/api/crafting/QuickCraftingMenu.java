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
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import java.util.Optional;

/**
 * 自定义合成台菜单（COMBINED 模式：物品 + 流体 → 物品）。
 * <p>
 * 槽位布局（按索引）：
 * <ol>
 *   <li>索引 0：结果槽（{@link QuickResultSlot}）</li>
 *   <li>索引 1 .. slotCount：物品合成网格（rows × cols）</li>
 *   <li>物品之后：玩家背包（3×9）、快捷栏（9）。</li>
 * </ol>
 * <p>
 * 注意：流体输入不走 Slot 机制（没有 Slot 能直接携带 FluidStack）；
 * Menu 通过 BlockEntity / SimpleContainer 中的 fluid view（CombinedFluidInput）在
 * 配方匹配（slotsChanged → getRecipeFor）时把物品与流体一起打成 CombinedRecipeInput，
 * 传给 QuickCombinedRecipe.matches(...)。
 * <p>
 * 合成取出（QuickResultSlot.onTake）时：
 * - 物品部分：和现有机制一样，每个物品网格槽扣 1；
 * - 流体部分：遍历 QuickCombinedRecipe.getFluidAmounts()，逐 tank 调用
 *   blockEntity.drainForRecipe(i, mb, EXECUTE)。
 */
public class QuickCraftingMenu extends AbstractContainerMenu {
    public static final int RESULT_SLOT = 0;

    private final QuickCraftingRecipeEntry recipeEntry;
    /** 物品合成网格容器：服务端为方块实体；客户端为占位 SimpleContainer */
    private final Container craftGrid;
    /** 结果容器（单槽） */
    private final ResultContainer resultSlots;
    private final ContainerLevelAccess access;
    private final Player player;
    /**
     * 流体输入视图（由方块实体提供 tank 实时状态；客户端路径为 EMPTY，仅由服务端下发结果）
     */
    private final QuickCombinedRecipe.CombinedFluidInput fluidInput;
    /** 方块实体（仅服务端有值，客户端为 null）—— 流体扣除、BE 通知用 */
    private final QuickCraftingBlockEntity blockEntity;
    /** 可重用的 RecipeInput 包装（物品 + 流体合并）：slotsChanged 热路径零分配 */
    private final QuickCombinedRecipe.CombinedRecipeInput reusableCombinedInput;
    /** 可重用的物品 RecipeInput 包装（非 COMBINED 模式直接走它） */
    private final GridRecipeInput reusableItemInput;

    // 玩家背包索引边界（quickMoveStack 使用）
    private final int gridStart;
    private final int gridEnd;
    private final int invStart;
    private final int hotbarStart;
    private final int hotbarEnd;

    /** 服务端构造：使用方块实体作为合成网格容器。 */
    public QuickCraftingMenu(MenuType<QuickCraftingMenu> menuType, int containerId, Inventory inventory,
                             QuickCraftingBlockEntity blockEntity) {
        super(menuType, containerId);
        this.recipeEntry = blockEntity.getRecipeEntry();
        this.craftGrid = blockEntity;
        this.resultSlots = new ResultContainer();
        this.access = ContainerLevelAccess.create(blockEntity.getLevel(), blockEntity.getBlockPos());
        this.player = inventory.player;
        this.blockEntity = blockEntity;
        this.fluidInput = new BlockEntityFluidView(blockEntity);
        this.gridStart = 1;
        this.gridEnd = 1 + recipeEntry.slotCount();
        this.invStart = gridEnd;
        this.hotbarStart = invStart + 27;
        this.hotbarEnd = hotbarStart + 9;
        this.reusableItemInput = new GridRecipeInput(this.craftGrid);
        this.reusableCombinedInput = new QuickCombinedRecipe.CombinedRecipeInput(this.reusableItemInput, this.fluidInput);
        addSlots(inventory);
    }

    /** 客户端构造入口：使用占位容器重建菜单。 */
    public static QuickCraftingMenu clientMenu(MenuType<QuickCraftingMenu> menuType, int containerId,
                                               Inventory inventory, QuickCraftingRecipeEntry recipeEntry) {
        return new QuickCraftingMenu(menuType, containerId, inventory, recipeEntry,
                new SimpleContainer(recipeEntry.slotCount()), ContainerLevelAccess.NULL, null);
    }

    /** 内部通用构造：供客户端路径使用。 */
    private QuickCraftingMenu(MenuType<QuickCraftingMenu> menuType, int containerId, Inventory inventory,
                              QuickCraftingRecipeEntry recipeEntry, Container craftGrid, ContainerLevelAccess access,
                              QuickCraftingBlockEntity blockEntity) {
        super(menuType, containerId);
        this.recipeEntry = recipeEntry;
        this.craftGrid = craftGrid;
        this.resultSlots = new ResultContainer();
        this.access = access;
        this.player = inventory.player;
        this.blockEntity = blockEntity;
        this.fluidInput = blockEntity != null ? new BlockEntityFluidView(blockEntity)
                : QuickCombinedRecipe.CombinedFluidInput.EMPTY;
        this.gridStart = 1;
        this.gridEnd = 1 + recipeEntry.slotCount();
        this.invStart = gridEnd;
        this.hotbarStart = invStart + 27;
        this.hotbarEnd = hotbarStart + 9;
        this.reusableItemInput = new GridRecipeInput(this.craftGrid);
        this.reusableCombinedInput = new QuickCombinedRecipe.CombinedRecipeInput(this.reusableItemInput, this.fluidInput);
        addSlots(inventory);
    }

    public QuickCraftingRecipeEntry getRecipeEntry() { return recipeEntry; }
    public Container getCraftGrid() { return craftGrid; }
    public ResultContainer getResultSlots() { return resultSlots; }
    public QuickCombinedRecipe.CombinedFluidInput fluidView() { return fluidInput; }

    /** 添加所有槽位（物品部分）。流体由 Screen 单独渲染。 */
    private void addSlots(Inventory inventory) {
        int rows = recipeEntry.rows();
        int cols = recipeEntry.cols();
        int gridStartX = 8;
        int gridStartY = 17;

        // 1. 结果槽（索引 0）
        int resultX = gridStartX + cols * 18 + 14;
        int resultY = gridStartY + Math.max(0, (rows - 1) * 18) / 2;
        this.addSlot(new QuickResultSlot(this.player, this.craftGrid, this.resultSlots, this, resultX, resultY));

        // 2. 物品合成网格槽（索引 1 .. slotCount）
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

    /** 合成网格变化时重新计算结果（仅服务端）。 */
    @Override
    public void slotsChanged(Container container) {
        this.access.execute((level, pos) -> {
            if (!level.isClientSide) {
                ServerPlayer serverPlayer = (ServerPlayer) this.player;
                ItemStack result = ItemStack.EMPTY;
                RecipeInput input;
                if (recipeEntry.mode().isCombined()) {
                    input = this.reusableCombinedInput; // 物品+流体打包
                } else {
                    input = this.reusableItemInput;
                }
                Optional<RecipeHolder<QuickCraftingRecipe>> recipe = level.getRecipeManager()
                        .getRecipeFor(recipeEntry.recipeType(), input, level);
                if (recipe.isPresent()) {
                    QuickCraftingRecipe qr = recipe.get().value();
                    // COMBINED 模式：需要验证流体（因为 RecipeManager.matches() 走的是
                    // QuickCraftingRecipe.matches(RecipeInput, Level)，也就是 EMPTY 流体视图。
                    // 这里再做一次针对流体的 matches，确保正确性。
                    if (qr instanceof QuickCombinedRecipe combined) {
                        if (!combined.matches(this.reusableItemInput, this.fluidInput)) {
                            return; // 流体不满足 → 直接返回空结果
                        }
                    }
                    ItemStack assembled = qr.assemble(input, level.registryAccess());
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
                if (!this.moveItemStackTo(stack, this.invStart, this.hotbarEnd, true)) {
                    return ItemStack.EMPTY;
                }
                slot.onQuickCraft(stack, original);
            } else if (index >= this.invStart && index < this.hotbarEnd) {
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
        return this.access.evaluate((level, pos) ->
                level.getBlockState(pos).getBlock() instanceof QuickCraftingBlock
                        && player.canInteractWithBlock(pos, 4.0), true);
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.container != this.resultSlots && super.canTakeItemForPickAll(stack, slot);
    }

    // ============================================================
    //  自定义槽位
    // ============================================================

    /** 物品网格槽：物品变化时触发 slotsChanged 重新计算结果。 */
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
     * 结果槽：取出时消耗每个物品合成槽 1 个，并根据 QuickCombinedRecipe 扣除对应流体 mb。
     */
    private static final class QuickResultSlot extends Slot {
        private final Player player;
        private final Container craftGrid;
        private final QuickCraftingMenu menu;
        private int removeCount;

        QuickResultSlot(Player player, Container craftGrid, ResultContainer result, QuickCraftingMenu menu,
                        int xPosition, int yPosition) {
            super(result, 0, xPosition, yPosition);
            this.player = player;
            this.craftGrid = craftGrid;
            this.menu = menu;
        }

        @Override public boolean mayPlace(ItemStack stack) { return false; }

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
                net.neoforged.neoforge.event.EventHooks.firePlayerCraftingEvent(this.player, stack, this.craftGrid);
            }
            this.removeCount = 0;
        }

        @Override
        public void onTake(Player player, ItemStack stack) {
            this.checkTakeAchievements(stack);

            // ---- 1. 消耗物品（每个非空合成槽 -1）----
            for (int i = 0; i < this.craftGrid.getContainerSize(); i++) {
                ItemStack s = this.craftGrid.getItem(i);
                if (!s.isEmpty()) {
                    this.craftGrid.removeItem(i, 1);
                }
            }

            // ---- 2. 消耗流体（仅当 COMBINED 模式且持有 BE 时）----
            RecipeHolder<?> usedRaw = ((ResultContainer) this.container).getRecipeUsed();
            if (usedRaw != null) {
                RecipeHolder<QuickCraftingRecipe> used = (RecipeHolder<QuickCraftingRecipe>) usedRaw;
                if (used.value() instanceof QuickCombinedRecipe combined
                        && this.menu.blockEntity != null) {
                    int[] amounts = combined.getFluidAmounts();
                    for (int fIdx = 0; fIdx < amounts.length; fIdx++) {
                        this.menu.blockEntity.drainForRecipe(fIdx, amounts[fIdx], IFluidHandler.FluidAction.EXECUTE);
                    }
                }
            }

            // 重新计算结果（可能仍能合成）
            this.menu.slotsChanged(this.menu.craftGrid);
        }

        @Override public boolean isFake() { return true; }
    }

    // ============================================================
    //  RecipeInput / CombinedFluidInput 适配
    // ============================================================

    /** 简单的物品 RecipeInput 适配器：将合成网格容器包装为配方输入。 */
    private static final class GridRecipeInput implements RecipeInput {
        private final Container container;
        GridRecipeInput(Container container) { this.container = container; }
        @Override public ItemStack getItem(int index) { return this.container.getItem(index); }
        @Override public int size() { return this.container.getContainerSize(); }
    }

    /** 从方块实体读取流体，作为 CombinedFluidInput。 */
    private static final class BlockEntityFluidView implements QuickCombinedRecipe.CombinedFluidInput {
        private final QuickCraftingBlockEntity be;
        BlockEntityFluidView(QuickCraftingBlockEntity be) { this.be = be; }
        @Override public FluidStack getFluid(int index) { return be.getFluidInTank(index); }
        @Override public int size() { return be.getFluidTankCount(); }
    }
}
