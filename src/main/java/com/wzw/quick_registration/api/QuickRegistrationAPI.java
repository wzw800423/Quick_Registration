package com.wzw.quick_registration.api;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.HashMap;
import java.util.Map;

/**
 * 快速注册核心管理类
 * 为每个模组提供独立的注册器管理，支持物品、方块、创造模式标签页等注册
 * 使用方法：
 * <pre>
 * public class MyMod {
 *     public static final QuickRegistrationAPI REG = QuickRegistrationAPI.create("mymod");
 *
 *     public MyMod(IEventBus modEventBus) {
 *         REG.register(modEventBus);
 *     }
 * }
 * </pre>
 */
public class QuickRegistrationAPI {
    private final String modId;
    private final DeferredRegister.Blocks blocks;
    private final DeferredRegister.Items items;
    private final DeferredRegister<CreativeModeTab> creativeTabs;
    private final DeferredRegister<Fluid> fluids;
    private final DeferredRegister<FluidType> fluidTypes;

    private static final Map<String, QuickRegistrationAPI> INSTANCES = new HashMap<>();

    private QuickRegistrationAPI(String modId) {
        this.modId = modId;
        this.blocks = DeferredRegister.createBlocks(modId);
        this.items = DeferredRegister.createItems(modId);
        this.creativeTabs = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, modId);
        this.fluids = DeferredRegister.create(Registries.FLUID, modId);
        this.fluidTypes = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, modId);
    }

    /**
     * 为指定模组创建注册管理实例（单例模式，同一modId只会创建一次）
     * @param modId 模组ID
     * @return QuickRegistrationAPI 实例
     */
    public static QuickRegistrationAPI create(String modId) {
        return INSTANCES.computeIfAbsent(modId, QuickRegistrationAPI::new);
    }

    /**
     * 获取已存在的模组注册实例（如果不存在会抛出异常）
     */
    public static QuickRegistrationAPI get(String modId) {
        QuickRegistrationAPI api = INSTANCES.get(modId);
        if (api == null) {
            throw new IllegalStateException("QuickRegistrationAPI for mod '" + modId + "' has not been created yet. Call create(modId) first.");
        }
        return api;
    }

    /**
     * 注册所有 DeferredRegister 到模组事件总线
     * 必须在模组构造函数中调用
     */
    public void register(IEventBus modEventBus) {
        blocks.register(modEventBus);
        items.register(modEventBus);
        creativeTabs.register(modEventBus);
        fluids.register(modEventBus);
        fluidTypes.register(modEventBus);
    }

    public String getModId() {
        return modId;
    }

    public DeferredRegister.Blocks getBlocks() {
        return blocks;
    }

    public DeferredRegister.Items getItems() {
        return items;
    }

    public DeferredRegister<CreativeModeTab> getCreativeTabs() {
        return creativeTabs;
    }

    public DeferredRegister<Fluid> getFluids() {
        return fluids;
    }

    public DeferredRegister<FluidType> getFluidTypes() {
        return fluidTypes;
    }

    /**
     * 便捷方法：获取物品构建器
     */
    public ItemBuilder itemBuilder() {
        return new ItemBuilder(this);
    }

    /**
     * 便捷方法：获取方块构建器
     */
    public BlockBuilder blockBuilder() {
        return new BlockBuilder(this);
    }

    /**
     * 便捷方法：获取流体构建器
     */
    public FluidBuilder fluidBuilder() {
        return new FluidBuilder(this);
    }

    /**
     * 便捷方法：获取创造模式标签页构建器
     */
    public CreativeTabBuilder creativeTabBuilder() {
        return new CreativeTabBuilder(this);
    }
}
