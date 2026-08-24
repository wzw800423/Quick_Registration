package com.wzw.quick_registration.api.gui;

import com.wzw.quick_registration.api.QuickCraftingRecipeEntry;
import net.minecraft.resources.ResourceLocation;

/**
 * 内置 GUI 布局工厂。
 * <p>
 * 依据 {@link GuiStyle} + {@link QuickCraftingRecipeEntry} 的 rows/cols，
 * 计算合成网格、结果槽、玩家背包的像素坐标，以及背景纹理。
 * <p>
 * 三种内置风格的差异：
 * <ul>
 *   <li><b>GRID_3X3</b>：以原版工作台（176×166）为基准，网格 (cols×rows) 水平与垂直居中，
 *       结果槽放在网格右侧（cols*18 + 14px），垂直居中对齐。</li>
 *   <li><b>GRID_3X2</b>：以 176×150 的紧凑矩形为基准，网格更紧凑，
 *       适合 rows ≤ 2 的机加工场景。</li>
 *   <li><b>SLOT_HORIZONTAL_5X1</b>：以 220×120 的宽扁矩形为基准，
 *       横向长条形网格，结果槽放在最右侧，适合枪械组装台。</li>
 * </ul>
 * 所有坐标与原版一样基于 18px 一个槽位。
 */
public final class BuiltinScreenFactory {
    private BuiltinScreenFactory() {}

    /** 默认背景：minecraft:textures/gui/container/crafting_table.png */
    public static final ResourceLocation DEFAULT_BACKGROUND = ResourceLocation.withDefaultNamespace(
            "textures/gui/container/crafting_table.png");

    /**
     * 依据指定风格 + 配方元数据 + 背景纹理，计算完整的像素布局。
     *
     * @param style      GUI 风格（AUTO 会在此处被解析为具体风格）
     * @param entry      配方条目（决定 rows/cols）
     * @param background 可选自定义背景纹理；为 null 时使用 {@link #DEFAULT_BACKGROUND}
     */
    public static BuiltinScreenLayout compute(GuiStyle style, QuickCraftingRecipeEntry entry,
                                              ResourceLocation background) {
        GuiStyle resolved = style.resolve(entry.rows(), entry.cols());
        ResourceLocation bg = background != null ? background : DEFAULT_BACKGROUND;
        return switch (resolved) {
            case GRID_3X3       -> layoutGrid3x3(entry, bg);
            case GRID_3X2       -> layoutGrid3x2(entry, bg);
            case SLOT_HORIZONTAL_5X1 -> layoutHorizontal5x1(entry, bg);
            case AUTO           -> throw new AssertionError("AUTO should have been resolved");
        };
    }

    // =================================================================
    //  3×3 工作台风格（以原版 crafting_table.png 176×166 为基准）
    // =================================================================
    private static BuiltinScreenLayout layoutGrid3x3(QuickCraftingRecipeEntry e, ResourceLocation bg) {
        int imageWidth = e.hasFluidInputs() ? 206 : 176; // +30 放 1-4 个 tank
        int imageHeight = 166;
        int gridW = e.cols() * 18;
        int gridH = e.rows() * 18;
        int area3x3X = e.hasFluidInputs() ? 60 : 30; // 左侧留 30 放流体 tank
        int area3x3Y = 17;
        int area3x3W = 3 * 18;
        int area3x3H = 3 * 18;
        int gridStartX = area3x3X + (area3x3W - gridW) / 2;
        int gridStartY = area3x3Y + (area3x3H - gridH) / 2;
        int resultX = area3x3X + area3x3W + 14;
        int resultY = area3x3Y + (area3x3H - 18) / 2;
        int playerInvStartY = 84;
        int fx = -1, fy = -1, ft = 0;
        if (e.hasFluidInputs()) {
            ft = e.fluidTanks();
            fx = 18;
            fy = 17 + (area3x3H - BuiltinScreenLayout.TANK_H) / 2;
        }
        return new BuiltinScreenLayout(imageWidth, imageHeight,
                gridStartX, gridStartY, resultX, resultY, playerInvStartY,
                fx, fy, ft, 4, bg);
    }

    // =================================================================
    //  3×2 机加工台紧凑风格（176×150）
    // =================================================================
    private static BuiltinScreenLayout layoutGrid3x2(QuickCraftingRecipeEntry e, ResourceLocation bg) {
        int imageWidth = e.hasFluidInputs() ? 206 : 176;
        int imageHeight = 150;
        int gridW = e.cols() * 18;
        int gridH = e.rows() * 18;
        int areaX = e.hasFluidInputs() ? 50 : 20;
        int areaY = 20;
        int areaW = 3 * 18;
        int areaH = 2 * 18;
        int gridStartX = areaX + (areaW - gridW) / 2;
        int gridStartY = areaY + (areaH - gridH) / 2;
        int resultX = areaX + areaW + 14;
        int resultY = areaY + (areaH - 18) / 2;
        int playerInvStartY = imageHeight - 82;
        int fx = -1, fy = -1, ft = 0;
        if (e.hasFluidInputs()) {
            ft = e.fluidTanks();
            fx = 12;
            fy = 17;
        }
        return new BuiltinScreenLayout(imageWidth, imageHeight,
                gridStartX, gridStartY, resultX, resultY, playerInvStartY,
                fx, fy, ft, 4, bg);
    }

    // =================================================================
    //  5×1 枪械组装台宽扁风格（220×120）
    // =================================================================
    private static BuiltinScreenLayout layoutHorizontal5x1(QuickCraftingRecipeEntry e, ResourceLocation bg) {
        int imageWidth = e.hasFluidInputs() ? 250 : 220;
        int imageHeight = 120;
        int gridW = e.cols() * 18;
        int areaW = 5 * 18;
        int gridStartX = (e.hasFluidInputs() ? 38 : 8) + (areaW - gridW) / 2;
        int gridStartY = 28;
        int resultX = gridStartX + areaW + 10;
        int resultY = gridStartY;
        int playerInvStartY = imageHeight - 82;
        int fx = -1, fy = -1, ft = 0;
        if (e.hasFluidInputs()) {
            ft = e.fluidTanks();
            fx = 8;
            fy = 14;
        }
        return new BuiltinScreenLayout(imageWidth, imageHeight,
                gridStartX, gridStartY, resultX, resultY, playerInvStartY,
                fx, fy, ft, 4, bg);
    }
}
