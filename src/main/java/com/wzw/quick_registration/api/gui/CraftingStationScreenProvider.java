package com.wzw.quick_registration.api.gui;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.network.chat.Component;

/**
 * 合成台 Screen 工厂接口。
 * <p>
 * 允许用户为某个合成台提供自定义 Screen 实现，而不必使用
 * {@link QuickCraftingAbstractScreen} 的内置渲染。
 * <p>
 * 当 {@link com.wzw.quick_registration.api.CraftingStationBuilder#screenProvider}
 * 显式提供了此接口的实现时，自动注册流程将使用它代替内置 Screen。
 *
 * @param <M> 菜单类型（通常是 QuickCraftingMenu 或其子类）
 * @param <S> 对应的 Screen 类型
 */
@FunctionalInterface
public interface CraftingStationScreenProvider<M extends AbstractContainerMenu, S extends Screen> {
    /**
     * 创建一个 Screen 实例（在客户端菜单打开时由 Minecraft 调用）。
     *
     * @param menu          已构造好的菜单（服务端 / 客户端都可用的同步容器）
     * @param playerInv     打开菜单的玩家背包
     * @param title         菜单标题（来自方块名称或自定义）
     * @return 可渲染的 Screen
     */
    S create(M menu, Inventory playerInv, Component title);
}
