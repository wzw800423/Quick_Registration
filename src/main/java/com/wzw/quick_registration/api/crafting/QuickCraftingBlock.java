package com.wzw.quick_registration.api.crafting;

import com.mojang.serialization.MapCodec;
import com.wzw.quick_registration.api.QuickCraftingRecipeEntry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nullable;
import java.util.function.Supplier;

/**
 * 自定义合成台方块。
 * <p>
 * 继承 {@link BaseEntityBlock} 以支持方块实体；通过覆盖 {@link #getRenderShape}
 * 返回 {@link RenderShape#MODEL}（基类默认 INVISIBLE 会吞掉普通模型）。
 * <p>
 * 右键交互使用与原版工作台相同的 {@link SimpleMenuProvider} 模式，
 * 在服务端从方块实体构造 {@link QuickCraftingMenu}；客户端则由
 * {@link net.minecraft.world.inventory.MenuType} 通过 {@link QuickCraftingMenu#clientMenu}
 * 重建占位菜单。
 */
public class QuickCraftingBlock extends BaseEntityBlock {
    private final QuickCraftingRecipeEntry recipeEntry;
    private final Supplier<net.minecraft.world.level.block.entity.BlockEntityType<QuickCraftingBlockEntity>> typeSupplier;
    private final Supplier<net.minecraft.world.inventory.MenuType<QuickCraftingMenu>> menuTypeSupplier;

    // 方块状态编解码器：序列化时只保存 BlockBehaviour.Properties；
    // 反序列化时用同一个 recipeEntry / supplier 重建（方块本身是注册表单例，正常情况下不触发反序列化重建）。
    // 注意：必须在构造函数体中赋值，因为 simpleCodec 的 lambda 引用了上方 blank final 字段，
    // 在字段初始化器中引用会导致“变量可能未初始化”编译错误。
    private final MapCodec<QuickCraftingBlock> codec;

    public QuickCraftingBlock(BlockBehaviour.Properties properties,
                              QuickCraftingRecipeEntry recipeEntry,
                              Supplier<net.minecraft.world.level.block.entity.BlockEntityType<QuickCraftingBlockEntity>> typeSupplier,
                              Supplier<net.minecraft.world.inventory.MenuType<QuickCraftingMenu>> menuTypeSupplier) {
        super(properties);
        this.recipeEntry = recipeEntry;
        this.typeSupplier = typeSupplier;
        this.menuTypeSupplier = menuTypeSupplier;
        // 在字段赋值后初始化 codec，lambda 捕获构造函数参数（effectively final）
        this.codec = BlockBehaviour.simpleCodec(
                props -> new QuickCraftingBlock(props, recipeEntry, typeSupplier, menuTypeSupplier));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return codec;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new QuickCraftingBlockEntity(pos, state, recipeEntry, typeSupplier, menuTypeSupplier);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        MenuProvider provider = state.getMenuProvider(level, pos);
        if (provider != null) {
            player.openMenu(provider);
        }
        return InteractionResult.CONSUME;
    }

    @Nullable
    @Override
    protected MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof QuickCraftingBlockEntity craftingBE) {
            return new SimpleMenuProvider(
                    (containerId, inventory, player) -> new QuickCraftingMenu(menuTypeSupplier.get(), containerId, inventory, craftingBE),
                    Component.translatable(state.getBlock().getDescriptionId())
            );
        }
        return null;
    }
}
