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
        ResourceLocation background
) {
    /** 快捷栏相对主背包的垂直偏移（4 行 × 18px + 4px 间距 = 58px，与原版一致） */
    public static final int HOTBAR_OFFSET = 58;
}
