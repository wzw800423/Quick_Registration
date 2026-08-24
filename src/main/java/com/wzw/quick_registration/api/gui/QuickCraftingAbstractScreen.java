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
 * 决定背景纹理尺寸、合成网格坐标、结果槽坐标、流体槽坐标与玩家背包坐标，
 * 并在渲染阶段按这些坐标绘制背景纹理、标题、流体槽占位框以及玩家背包标签。
 *
 * <p>说明：流体视觉渲染（流体高度+颜色）需要服务端 → 客户端的 tank 状态同步
 * （通常通过 Menu 的自定义数据或 BlockEntity 的 getUpdatePacket / setBlockStateUpdate 机制），
 * 属于更完整的网络层工作，当前基类只负责绘制空槽框架与简单悬浮提示。
 */
public class QuickCraftingAbstractScreen extends AbstractContainerScreen<QuickCraftingMenu> {

    protected final BuiltinScreenLayout layout;

    public QuickCraftingAbstractScreen(QuickCraftingMenu menu, Inventory playerInv, Component title,
                                       BuiltinScreenLayout layout) {
        super(menu, playerInv, title);
        this.layout = layout;
        this.imageWidth = layout.imageWidth();
        this.imageHeight = layout.imageHeight();
        this.inventoryLabelX = 8;
        this.inventoryLabelY = layout.playerInvStartY() - 10;
        this.titleLabelX = (this.imageWidth - this.font.width(this.title)) / 2;
        this.titleLabelY = 6;
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        ResourceLocation tex = layout.background();
        int left = this.leftPos;
        int top = this.topPos;
        guiGraphics.blit(tex, left, top, 0, 0, this.imageWidth, this.imageHeight);

        // 流体槽占位框架（仅 COMBINED 模式下有）
        if (layout.hasFluidTanks()) {
            drawEmptyTankFrames(guiGraphics, left, top);
        }
    }

    /**
     * 绘制空的流体槽外框（18×52）与内部背景。
     * 目前仅做占位：带 1px 深灰边框 + 稍浅的内部填充，整体风格贴近 MEK GUI。
     */
    private void drawEmptyTankFrames(GuiGraphics gfx, int left, int top) {
        final int W = BuiltinScreenLayout.TANK_W;
        final int H = BuiltinScreenLayout.TANK_H;
        final int count = layout.fluidTankCount();
        final int gap = layout.fluidTankGap();
        final int startX = left + layout.fluidTankX();
        final int y = top + layout.fluidTankY();

        for (int i = 0; i < count; i++) {
            int x = startX + i * (W + gap);
            // 外部 1px 深色边（模拟 tank 玻璃壁）
            gfx.fill(x, y, x + W, y + H, 0xFF3F3F3F);
            // 内部背景（半透明深灰）
            gfx.fill(x + 1, y + 1, x + W - 1, y + H - 1, 0xFF8B8B8B);
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics, mouseX, mouseY, partialTick);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        // 流体槽悬浮提示（无流体时显示占位文字，不暴露服务端流体细节）
        if (layout.hasFluidTanks()) {
            drawTankTooltips(guiGraphics, mouseX, mouseY);
        }
        this.renderTooltip(guiGraphics, mouseX, mouseY);
    }

    private void drawTankTooltips(GuiGraphics gfx, int mx, int my) {
        if (!isHovering(layout.fluidTankX(), layout.fluidTankY(),
                layout.fluidTankCount() * (BuiltinScreenLayout.TANK_W + layout.fluidTankGap()) - layout.fluidTankGap(),
                BuiltinScreenLayout.TANK_H, mx, my)) {
            return;
        }
        int idx = (mx - this.leftPos - layout.fluidTankX()) / (BuiltinScreenLayout.TANK_W + layout.fluidTankGap());
        if (idx < 0) idx = 0;
        if (idx >= layout.fluidTankCount()) idx = layout.fluidTankCount() - 1;
        gfx.renderTooltip(this.font, Component.literal("Tank " + (idx + 1)), mx, my);
    }

    public static CraftingStationScreenProvider<QuickCraftingMenu, QuickCraftingAbstractScreen> builtinProvider(
            GuiStyle style, ResourceLocation background) {
        return (menu, inv, title) -> {
            BuiltinScreenLayout layout = BuiltinScreenFactory.compute(style, menu.getRecipeEntry(), background);
            return new QuickCraftingAbstractScreen(menu, inv, title, layout);
        };
    }
}
