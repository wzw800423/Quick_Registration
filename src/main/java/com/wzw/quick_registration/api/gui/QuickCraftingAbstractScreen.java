package com.wzw.quick_registration.api.gui;

import com.wzw.quick_registration.api.crafting.QuickCraftingMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * 合成台通用 Screen 基类（内置默认实现）。
 * <p>
 * 由 {@link BuiltinScreenFactory#compute} 得到的 {@link BuiltinScreenLayout}
 * 决定背景纹理尺寸、合成网格坐标、结果槽坐标与玩家背包坐标，
 * 并在渲染阶段按这些坐标绘制背景纹理、标题以及玩家背包标签。
 * <p>
 * <b>为什么 QuickCraftingMenu 已经固定了槽位坐标，Screen 还要再算一遍？</b><br>
 * 因为菜单槽位的像素坐标（Slot.x / Slot.y）在菜单构造时就写入了，
 * Screen 只负责绘制背景 PNG —— 两者必须使用同一套坐标体系，
 * 所以槽位坐标计算逻辑（见 {@link QuickCraftingMenu#addSlots}）
 * 与本类的 layout 计算逻辑保持相同的默认参数即可。
 *
 * <p>用户可通过继承此类覆盖额外渲染，或在 Builder 中使用
 * {@link CraftingStationScreenProvider} 完全替换 Screen。
 */
public class QuickCraftingAbstractScreen extends AbstractContainerScreen<QuickCraftingMenu> {

    protected final BuiltinScreenLayout layout;

    /**
     * 由 {@link #builtinProvider} 或子类调用。
     */
    public QuickCraftingAbstractScreen(QuickCraftingMenu menu, Inventory playerInv, Component title,
                                       BuiltinScreenLayout layout) {
        super(menu, playerInv, title);
        this.layout = layout;
        this.imageWidth = layout.imageWidth();
        this.imageHeight = layout.imageHeight();
        // inventoryLabelX/Y 决定「玩家背包」标签渲染位置，默认在主背包上方
        this.inventoryLabelX = 8;
        this.inventoryLabelY = layout.playerInvStartY() - 10;
        // titleLabelX/Y 决定标题渲染位置，默认水平居中在背景顶部
        this.titleLabelX = (this.imageWidth - this.font.width(this.title)) / 2;
        this.titleLabelY = 6;
    }

    // =================================================================
    //  背景渲染（blit 背景 PNG，槽位由 Slot 自行渲染高亮/物品堆）
    // =================================================================
    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        ResourceLocation tex = layout.background();
        int left = this.leftPos;
        int top = this.topPos;
        // 全屏 blit（假设 PNG 与 imageWidth / imageHeight 同尺寸）
        guiGraphics.blit(tex, left, top, 0, 0, this.imageWidth, this.imageHeight);
    }

    // =================================================================
    //  顶层渲染：背景 → 槽位物品 → 前景（标签/悬浮提示）
    // =================================================================
    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // 1. 灰色半透明背景（原版菜单标准行为）
        this.renderBackground(guiGraphics, mouseX, mouseY, partialTick);
        // 2. 背景 PNG + 槽位
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        // 3. 光标所在槽位的悬浮物品提示
        this.renderTooltip(guiGraphics, mouseX, mouseY);
    }

    /**
     * 返回内置默认的 {@link CraftingStationScreenProvider}，使用本类作为 Screen 实现。
     * <p>
     * 由自动注册流程在无自定义 Screen 时调用。
     *
     * @param style      GUI 风格（AUTO 会按 recipeEntry 解析）
     * @param background 自定义背景纹理；为 null 用原版工作台背景
     */
    public static CraftingStationScreenProvider<QuickCraftingMenu, QuickCraftingAbstractScreen> builtinProvider(
            GuiStyle style, ResourceLocation background) {
        return (menu, inv, title) -> {
            BuiltinScreenLayout layout = BuiltinScreenFactory.compute(style, menu.getRecipeEntry(), background);
            return new QuickCraftingAbstractScreen(menu, inv, title, layout);
        };
    }
}
