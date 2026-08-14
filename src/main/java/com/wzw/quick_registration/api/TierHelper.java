package com.wzw.quick_registration.api;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

/**
 * 工具材料/护甲材料帮助类（适配1.21.1）
 * 在1.21+中，Tier/ArmorMaterial 需要通过 DeferredRegister 注册后才能使用
 * 此类提供：
 *   - 快速创建 DeferredRegister 用于材料注册
 *   - 原版材料参数参考表（方便调参）
 *   - 常用材料的快速配置建议
 */
public class TierHelper {

    /**
     * 1.21+ 中 Tier(工具材料) 不再需要通过 DeferredRegister 注册，可直接构建
     * 使用方式（无需注册，直接使用）：
     * <pre>
     * public static final Tier RUBY_TIER = Tier.builder()
     *         .uses(2000)
     *         .speed(8.0F)
     *         .attackDamageBonus(3.0F)
     *         .enchantmentValue(12)
     *         .repairIngredient(() -> Ingredient.of(ModItems.RUBY.get()))
     *         .build();
     * </pre>
     * 本方法保留以保证API兼容，返回null（不要再使用返回值注册）
     */
    @Deprecated
    public static DeferredRegister<Tier> createTierRegister(String modId) {
        return null;
    }

    /**
     * 为护甲材料(ArmorMaterial)创建独立的 DeferredRegister
     * 1.21+ 中 ArmorMaterial 需通过此方法注册，再使用 Holder 引用
     */
    public static DeferredRegister<ArmorMaterial> createArmorMaterialRegister(String modId) {
        return DeferredRegister.create(Registries.ARMOR_MATERIAL, modId);
    }

    // ============================================================
    // 原版 Tier 参数参考（用于自定义材料对标）
    // ============================================================

    /** 获取原版工具材料的参数参考（返回文本说明） */
    public static Component getVanillaTierReference() {
        return Component.literal("""
                === 原版 Tier 参数参考（1.21） ===
                WOOD:     等级=0, 耐久=59,   挖速=2.0,  伤害=0.0, 附魔=15
                STONE:    等级=1, 耐久=131,  挖速=4.0,  伤害=1.0, 附魔=5
                IRON:     等级=2, 耐久=250,  挖速=6.0,  伤害=2.0, 附魔=14
                DIAMOND:  等级=3, 耐久=1561, 挖速=8.0,  伤害=3.0, 附魔=10
                GOLD:     等级=0, 耐久=32,   挖速=12.0, 伤害=0.0, 附魔=22
                NETHERITE:等级=4, 耐久=2031, 挖速=9.0,  伤害=4.0, 附魔=15
                """);
    }

    /** 获取原版护甲材料的参数参考（返回文本说明） */
    public static Component getVanillaArmorReference() {
        return Component.literal("""
                === 原版 ArmorMaterial 参数参考（1.21） ===
                耐久因子 -> 各部位耐久 = 基础值*因子 [盔11,甲16,腿15,靴13]
                防御值   -> [头盔, 胸甲, 护腿, 靴子]
                
                LEATHER:   耐久=5,   防御=[2,3,2,1], 韧性=0,   附魔=15, 击退抗性=0
                CHAIN:     耐久=5,   防御=[2,5,4,1], 韧性=0,   附魔=12, 击退抗性=0
                IRON:      耐久=15,  防御=[2,6,5,2], 韧性=0,   附魔=9,  击退抗性=0
                GOLD:      耐久=7,   防御=[2,5,3,1], 韧性=0,   附魔=25, 击退抗性=0
                DIAMOND:   耐久=33,  防御=[3,8,6,3], 韧性=2,   附魔=10, 击退抗性=0
                NETHERITE: 耐久=37,  防御=[3,8,6,3], 韧性=3,   附魔=15, 击退抗性=0.1
                TURTLE:    耐久=9,   防御=[2,5,4,1], 韧性=0,   附魔=9,  击退抗性=0
                """);
    }

    /**
     * 便捷方法：根据修复材料创建 Ingredient
     * 示例：TierHelper.repairItem(() -> myGemItem)
     */
    public static Holder<Ingredient> repairItem(Supplier<Item> item) {
        return Holder.direct(Ingredient.of(item.get()));
    }

    /**
     * 创建 ResourceLocation（兼容1.21方式）
     */
    public static ResourceLocation location(String modId, String path) {
        return ResourceLocation.fromNamespaceAndPath(modId, path);
    }
}
