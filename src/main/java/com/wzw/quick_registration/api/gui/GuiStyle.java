package com.wzw.quick_registration.api.gui;

/**
 * 内置 GUI 布局风格枚举。
 * <p>
 * 决定合成网格、结果槽、玩家背包的像素坐标排布，
 * 以及窗口整体尺寸（imageWidth / imageHeight）。
 *
 * <ul>
 *   <li>{@link #GRID_3X3}  — 标准 3×3 工作台布局（列数不同时自动按 cols 居中）</li>
 *   <li>{@link #GRID_3X2}  — 机加工台 3×2 紧凑布局（宽矩形网格 + 右侧结果槽）</li>
 *   <li>{@link #SLOT_HORIZONTAL_5X1} — 枪械组装台 5×1 横向长条布局（结果槽置于右侧）</li>
 *   <li>{@link #AUTO}  — 按 QuickCraftingRecipeEntry 的 rows/cols 自动选择最接近的风格</li>
 * </ul>
 *
 * 每种风格都支持通过 {@link com.wzw.quick_registration.api.CraftingStationBuilder#background}
 * 覆盖默认背景纹理。
 */
public enum GuiStyle {
    /** 3×3 工作台风格；若 cols != 3，网格会水平居中 */
    GRID_3X3,
    /** 3×2 机加工台紧凑风格；若 rows/cols 不同则按比例缩放 */
    GRID_3X2,
    /** 5×1 横向长条组装台风格；若 cols != 5 则水平居中 */
    SLOT_HORIZONTAL_5X1,
    /** 根据 RecipeEntry.rows/cols 自动匹配最接近的风格 */
    AUTO;

    /**
     * 若为 AUTO，依据 rows/cols 解析为具体风格。
     */
    public GuiStyle resolve(int rows, int cols) {
        if (this != AUTO) return this;
        if (rows == 1 && cols >= 4) return SLOT_HORIZONTAL_5X1;
        if (rows <= 2) return GRID_3X2;
        return GRID_3X3;
    }
}
