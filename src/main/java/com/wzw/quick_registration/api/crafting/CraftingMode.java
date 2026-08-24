package com.wzw.quick_registration.api.crafting;

/**
 * 自定义合成配方匹配模式
 *
 * - BOTH: 同时支持 shaped + shapeless（默认）
 * - SHAPED_ONLY: 仅支持有序合成（pattern + define）
 * - SHAPELESS_ONLY: 仅支持无序合成（任意摆放）
 * - SLOT_BASED: 命名槽位匹配（按 slot index 一一检查 item/tag）
 * - COMBINED: MEK 风格组合配方：物品槽 (数量可调) + 可选流体输入槽 (数量可调) → 单物品输出
 */
public enum CraftingMode {
    BOTH,
    SHAPED_ONLY,
    SHAPELESS_ONLY,
    SLOT_BASED,
    COMBINED;

    /** 是否支持 shaped 配方 */
    public boolean supportsShaped() {
        return this == BOTH || this == SHAPED_ONLY;
    }

    /** 是否支持 shapeless 配方 */
    public boolean supportsShapeless() {
        return this == BOTH || this == SHAPELESS_ONLY;
    }

    /** 是否为 slot_based 配方 */
    public boolean isSlotBased() {
        return this == SLOT_BASED;
    }

    /** 是否为 MEK 风格 combined 配方（物品 + 可选流体 → 物品） */
    public boolean isCombined() {
        return this == COMBINED;
    }
}
