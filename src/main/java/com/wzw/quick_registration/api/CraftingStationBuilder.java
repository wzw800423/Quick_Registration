package com.wzw.quick_registration.api;

import com.wzw.quick_registration.api.crafting.QuickCraftingBlock;
import com.wzw.quick_registration.api.crafting.QuickCraftingBlockEntity;
import com.wzw.quick_registration.api.crafting.QuickCraftingMenu;
import com.wzw.quick_registration.api.gui.CraftingStationScreenProvider;
import com.wzw.quick_registration.api.gui.GuiStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.function.Supplier;

/**
 * 合成台方块构建器。
 * <p>
 * 一次性注册一个合成台所需的全部组件：
 * <ul>
 *   <li>{@link QuickCraftingBlock} 方块（含 {@link net.minecraft.world.level.block.entity.BlockEntity}）</li>
 *   <li>{@link BlockItem} 方块物品</li>
 *   <li>{@link BlockEntityType} 方块实体类型</li>
 *   <li>{@link MenuType} 菜单类型（客户端通过此类型重建菜单）</li>
 *   <li>GUI 风格 / 背景 / 自定义 Screen（可自动完成 Menu→Screen 绑定）</li>
 * </ul>
 * 返回的 {@link CraftingStationEntry} 持有所有注册句柄与 GUI 配置。
 *
 * <pre>{@code
 * public static final CraftingStationEntry STATION = REG.craftingStationBuilder()
 *     .id("machining_table")
 *     .recipe(MachiningRecipes.MACHINING)    // QuickCraftingRecipeEntry
 *     .properties(BlockBuilder.woodLike())
 *     .guiStyle(GuiStyle.GRID_3X2)
 *     .register();
 * }</pre>
 */
public class CraftingStationBuilder {
    private final QuickRegistrationAPI api;
    private String id;
    private QuickCraftingRecipeEntry recipeEntry;
    private BlockBehaviour.Properties properties = BlockBehaviour.Properties.of().strength(2.5F);
    private GuiStyle guiStyle = GuiStyle.AUTO;
    private ResourceLocation background = null;
    private CraftingStationScreenProvider<QuickCraftingMenu, ?> screenProvider = null;
    private Component title = null;

    public CraftingStationBuilder(QuickRegistrationAPI api) {
        this.api = api;
    }

    /** 必填：合成台方块 id（方块 / 物品 / 方块实体 / 菜单共用此名） */
    public CraftingStationBuilder id(String id) {
        this.id = id;
        return this;
    }

    /** 必填：关联的配方类型元数据（决定网格尺寸与 RecipeType） */
    public CraftingStationBuilder recipe(QuickCraftingRecipeEntry recipeEntry) {
        this.recipeEntry = recipeEntry;
        return this;
    }

    /** 可选：方块属性，默认 strength(2.5F) */
    public CraftingStationBuilder properties(BlockBehaviour.Properties properties) {
        this.properties = properties;
        return this;
    }

    /**
     * 可选：GUI 布局风格；默认 {@link GuiStyle#AUTO}（按 rows/cols 自动选择）。
     */
    public CraftingStationBuilder guiStyle(GuiStyle guiStyle) {
        this.guiStyle = guiStyle != null ? guiStyle : GuiStyle.AUTO;
        return this;
    }

    /**
     * 可选：自定义背景纹理；为 null 时使用原版工作台 PNG。
     * 建议：{@code ResourceLocation.fromNamespaceAndPath(modId, "textures/gui/xxx.png")}
     */
    public CraftingStationBuilder background(ResourceLocation background) {
        this.background = background;
        return this;
    }

    /**
     * 可选：完全自定义 Screen 工厂。
     * <p>
     * 若提供此配置，则忽略 {@link #guiStyle} 与 {@link #background}，
     * 由调用者完全负责 Screen 的构造与渲染。
     */
    public CraftingStationBuilder screenProvider(CraftingStationScreenProvider<QuickCraftingMenu, ?> provider) {
        this.screenProvider = provider;
        return this;
    }

    /**
     * 可选：自定义菜单标题（显示在 GUI 顶部）。
     * 若未设置，默认使用方块名称的翻译组件。
     */
    public CraftingStationBuilder title(Component title) {
        this.title = title;
        return this;
    }

    /**
     * 注册合成台全部组件并返回持有句柄的 {@link CraftingStationEntry}。
     */
    public CraftingStationEntry register() {
        if (id == null || id.isEmpty()) {
            throw new IllegalStateException("CraftingStationBuilder.id() 必须指定非空 id");
        }
        if (recipeEntry == null) {
            throw new IllegalStateException("CraftingStationBuilder.recipe() 必须指定 QuickCraftingRecipeEntry");
        }

        final QuickCraftingRecipeEntry recipe = this.recipeEntry;

        // 由于方块、方块实体、菜单之间存在循环引用（方块创建方块实体需要类型，
        // 类型 Builder 需要方块；菜单类型需要自身引用用于客户端重建），
        // 使用单元素数组延迟绑定句柄。
        @SuppressWarnings("unchecked")
        DeferredHolder<BlockEntityType<?>, BlockEntityType<QuickCraftingBlockEntity>>[] beRef =
                (DeferredHolder<BlockEntityType<?>, BlockEntityType<QuickCraftingBlockEntity>>[]) new DeferredHolder<?, ?>[1];
        @SuppressWarnings("unchecked")
        DeferredHolder<MenuType<?>, MenuType<QuickCraftingMenu>>[] menuRef =
                (DeferredHolder<MenuType<?>, MenuType<QuickCraftingMenu>>[]) new DeferredHolder<?, ?>[1];

        // 延迟解析的 Supplier：在运行期（注册完成后）才读取句柄
        final Supplier<BlockEntityType<QuickCraftingBlockEntity>> typeSupplier = () -> beRef[0].get();
        final Supplier<MenuType<QuickCraftingMenu>> menuTypeSupplier = () -> menuRef[0].get();

        // 1. 注册合成台方块（持有 recipe / 两个 Supplier，用于创建方块实体与菜单）
        DeferredBlock<QuickCraftingBlock> block = api.getBlocks().register(id,
                () -> new QuickCraftingBlock(properties, recipe, typeSupplier, menuTypeSupplier));

        // 2. 注册方块物品
        DeferredItem<BlockItem> blockItem = api.getItems().register(id,
                () -> new BlockItem(block.get(), new Item.Properties()));

        // 3. 注册方块实体类型（factory 引用 typeSupplier / menuTypeSupplier 间接拿到自身类型）
        beRef[0] = api.getBlockEntityTypes().register(id,
                () -> BlockEntityType.Builder.of(
                        (pos, state) -> new QuickCraftingBlockEntity(pos, state, recipe, typeSupplier, menuTypeSupplier),
                        block.get()
                ).build(null));

        // 4. 注册菜单类型（客户端菜单通过 MenuSupplier 重建，需引用自身 MenuType）
        menuRef[0] = api.getMenuTypes().register(id, () -> {
            @SuppressWarnings("unchecked")
            MenuType<QuickCraftingMenu>[] selfRef = (MenuType<QuickCraftingMenu>[]) new MenuType<?>[1];
            MenuType<QuickCraftingMenu> type = new MenuType<>(
                    (containerId, inv) -> QuickCraftingMenu.clientMenu(selfRef[0], containerId, inv, recipe),
                    FeatureFlags.VANILLA_SET
            );
            selfRef[0] = type;
            return type;
        });

        // 默认标题：使用方块的翻译键（block.<modid>.<id>）
        Component effectiveTitle = this.title != null
                ? this.title
                : Component.translatable("block." + api.getModId() + "." + id);

        CraftingStationEntry entry = new CraftingStationEntry(
                block, blockItem, beRef[0], menuRef[0], recipe,
                this.guiStyle, this.background, this.screenProvider, effectiveTitle);

        // 5. 注册到 API 内部列表，供 registerMenuScreens() 一次性绑定
        api.trackCraftingStation(entry);

        return entry;
    }
}
