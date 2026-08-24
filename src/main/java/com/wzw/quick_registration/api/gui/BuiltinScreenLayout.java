package com.wzw.quick_registration.api.gui;

import net.minecraft.resources.ResourceLocation;

/**
 * 内置 GUI 布局的像素坐标与尺寸描述。
 * <p>
 * 由 {@link BuiltinScreenFactory#compute} 根据 {@link GuiStyle} + 网格尺寸 + 背景纹理
 * 计算得到，供 {@link com.wzw.quick_registration.api.gui.QuickCraftingAbstractScreen}
 * 在渲染时读取。
 *
 * @param imageWidth       GUI 背景总宽（px）
 * @param imageHeight      GUI 背景总高（px）
 * @param gridStartX       合成网格左上角 X（px，18px/格）
 * @param gridStartY       合成网格左上角 Y（px）
 * @param resultX          结果槽 X（px）
 * @param resultY          结果槽 Y（px）
 * @param playerInvStartY  玩家主背包（3×9）首行 Y（px）
 * @param fluidTankX       首个流体槽左上角 X（px，18×52 的 tank）；-1 表示该配方无流体
 * @param fluidTankY       首个流体槽左上角 Y（px）
 * @param fluidTankCount   流体槽数量（0 表示无流体）
 * @param fluidTankGap     流体槽之间的 X 方向间距（px）
 * @param background       背景纹理 ResourceLocation
 */
public record BuiltinScreenLayout(
        int imageWidth,
        int imageHeight,
        int gridStartX,
        int gridStartY,
        int resultX,
        int resultY,
        int playerInvStartY,
        int fluidTankX,
        int fluidTankY,
        int fluidTankCount,
        int fluidTankGap,
        ResourceLocation background
) {
    /** 快捷栏相对主背包的垂直偏移（4 行 × 18px + 4px 间距 = 58px，与原版一致） */
    public static final int HOTBAR_OFFSET = 58;
    /** 单个流体 tank 的宽/高（tank W × H）：18 × 52 px，MEK 风格细高型 */
    public static final int TANK_W = 18;
    public static final int TANK_H = 52;

    /** 便捷构造（无流体）：为老代码保留的兼容构造入口。 */
    public BuiltinScreenLayout(int imageWidth, int imageHeight,
                               int gridStartX, int gridStartY,
                               int resultX, int resultY,
                               int playerInvStartY,
                               ResourceLocation background) {
        this(imageWidth, imageHeight, gridStartX, gridStartY, resultX, resultY, playerInvStartY,
                -1, -1, 0, 4, background);
    }

    /** 是否启用流体槽渲染 */
    public boolean hasFluidTanks() { return fluidTankCount > 0 && fluidTankX >= 0 && fluidTankY >= 0; }
}
