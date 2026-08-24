package com.wzw.quick_registration.api;

import com.wzw.quick_registration.api.crafting.QuickCraftingMenu;
import com.wzw.quick_registration.api.gui.CraftingStationScreenProvider;
import com.wzw.quick_registration.api.gui.GuiStyle;
import com.wzw.quick_registration.api.gui.QuickCraftingAbstractScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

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
 * <p>
 * GUI 自动注册：在客户端事件订阅器中调用
 * <pre>
 * {@code @SubscribeEvent}
 * public static void onRegisterScreens(RegisterMenuScreensEvent event) {
 *     MyMod.REG.registerMenuScreens(event);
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
    // 自定义合成系统相关注册器
    private final DeferredRegister<RecipeType<?>> recipeTypes;
    private final DeferredRegister<RecipeSerializer<?>> recipeSerializers;
    private final DeferredRegister<BlockEntityType<?>> blockEntityTypes;
    private final DeferredRegister<MenuType<?>> menuTypes;

    // 矿物世界生成相关注册器
    private final DeferredRegister<ConfiguredFeature<?, ?>> configuredFeatures;
    private final DeferredRegister<PlacedFeature> placedFeatures;
    private OreGenBuilder oreGenBuilder;

    /** 所有通过本 API 注册的合成台，用于批量 MenuScreens.register() */
    private final List<CraftingStationEntry> craftingStations = new ArrayList<>();

    private static final Map<String, QuickRegistrationAPI> INSTANCES = new HashMap<>();

    private QuickRegistrationAPI(String modId) {
        this.modId = modId;
        this.blocks = DeferredRegister.createBlocks(modId);
        this.items = DeferredRegister.createItems(modId);
        this.creativeTabs = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, modId);
        this.fluids = DeferredRegister.create(Registries.FLUID, modId);
        this.fluidTypes = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, modId);
        // 自定义合成系统注册器
        this.recipeTypes = DeferredRegister.create(Registries.RECIPE_TYPE, modId);
        this.recipeSerializers = DeferredRegister.create(Registries.RECIPE_SERIALIZER, modId);
        this.blockEntityTypes = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, modId);
        this.menuTypes = DeferredRegister.create(Registries.MENU, modId);
        this.configuredFeatures = DeferredRegister.create(Registries.CONFIGURED_FEATURE, modId);
        this.placedFeatures = DeferredRegister.create(Registries.PLACED_FEATURE, modId);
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
        // 自定义合成系统注册器
        recipeTypes.register(modEventBus);
        recipeSerializers.register(modEventBus);
        blockEntityTypes.register(modEventBus);
        menuTypes.register(modEventBus);
        // 矿物世界生成注册器
        if (oreGenBuilder != null) {
            oreGenBuilder.register(modEventBus);
        }
        // 如果用户没有通过 oreGenBuilder() 创建实例，仍然注册空的 DeferredRegister
        if (oreGenBuilder == null) {
            configuredFeatures.register(modEventBus);
            placedFeatures.register(modEventBus);
        }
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

    // ===== 自定义合成系统注册器 =====

    public DeferredRegister<RecipeType<?>> getRecipeTypes() {
        return recipeTypes;
    }

    public DeferredRegister<RecipeSerializer<?>> getRecipeSerializers() {
        return recipeSerializers;
    }

    public DeferredRegister<BlockEntityType<?>> getBlockEntityTypes() {
        return blockEntityTypes;
    }

    public DeferredRegister<MenuType<?>> getMenuTypes() {
        return menuTypes;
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
     * 便捷方法：获取自定义配方类型构建器
     */
    public RecipeTypeBuilder recipeTypeBuilder() {
        return new RecipeTypeBuilder(this);
    }

    /**
     * 便捷方法：获取合成台方块构建器
     */
    public CraftingStationBuilder craftingStationBuilder() {
        return new CraftingStationBuilder(this);
    }

    /**
     * 便捷方法：获取创造模式标签页构建器（完整名）
     */
    public CreativeTabBuilder creativeTabBuilder() {
        return new CreativeTabBuilder(this);
    }

    /**
     * 便捷方法：获取矿物世界生成构建器（首次调用延迟创建）
     */
    public OreGenBuilder oreGenBuilder() {
        if (oreGenBuilder == null) {
            oreGenBuilder = new OreGenBuilder(this);
        }
        return oreGenBuilder;
    }

    /**
     * 便捷方法：获取创造模式标签页构建器（短名，便于赋值给 TABS 变量）。
     * 返回的 {@link CreativeTabBuilder} 通过 {@link CreativeTabBuilder#name(String)}
     * 进入流式链式 API，可直接书写用户熟悉的风格：
     * <pre>{@code
     * public static final CreativeTabBuilder TABS = REG.tabs();
     * public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS
     *         .name("main")
     *         .title(Component.translatable("itemGroup." + MOD_ID + ".main"))
     *         .icon(() -> new ItemStack(ModItems.RUBY.get()))
     *         .displayItems((params, output) -> { ... })
     *         .register();
     * }</pre>
     */
    public CreativeTabBuilder tabs() {
        return new CreativeTabBuilder(this);
    }

    // ============================================================
    //  GUI 自动注册支持
    // ============================================================

    /**
     * 内部：由 {@link CraftingStationBuilder#register()} 调用，
     * 将已注册的合成台条目加入跟踪列表。
     */
    void trackCraftingStation(CraftingStationEntry entry) {
        this.craftingStations.add(entry);
    }

    /**
     * 返回所有通过本 API 注册的合成台条目（只读视图）。
     */
    public List<CraftingStationEntry> getCraftingStations() {
        return Collections.unmodifiableList(this.craftingStations);
    }

    /**
     * 为所有已跟踪的合成台批量注册 Menu → Screen 绑定。
     * <p>
     * <b>必须在客户端 Dist 的 {@link RegisterMenuScreensEvent} 订阅器中调用。</b>
     *
     * <pre>{@code
     * @EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT, bus = Bus.MOD)
     * public class ClientEvents {
     *     @SubscribeEvent
     *     public static void onRegisterScreens(RegisterMenuScreensEvent event) {
     *         MyMod.REG.registerMenuScreens(event);
     *     }
     * }
     * }</pre>
     *
     * <p>绑定规则：
     * <ol>
     *   <li>若 CraftingStationEntry 提供了自定义 {@link CraftingStationScreenProvider}，
     *       则优先使用该 provider 构造 Screen；</li>
     *   <li>否则使用内置 {@link QuickCraftingAbstractScreen}，按
     *       {@link GuiStyle} + 背景纹理配置渲染。</li>
     * </ol>
     * <p>
     * 为了避免编译期对 RegisterMenuScreensEvent 内部泛型签名（ScreenConstructor 的
     * {@code U extends Screen & MenuAccess<M>} 边界）的类型推断问题，本方法
     * 使用动态代理 + 反射调用注册流程，在运行时完成 SAM 适配。
     */
    public void registerMenuScreens(RegisterMenuScreensEvent event) {
        try {
            // 1. 解析 register(MenuType, ScreenConstructor) 方法与其 SAM 类型
            Method registerMethod = findRegisterMethod(event.getClass());
            Class<?> screenCtorClass = registerMethod.getParameterTypes()[1];

            // 2. 逐条注册
            for (CraftingStationEntry entry : this.craftingStations) {
                MenuType<?> menuType = entry.menuType().get();
                Object screenCtorProxy = createScreenConstructorProxy(screenCtorClass, entry);
                registerMethod.invoke(event, menuType, screenCtorProxy);
            }
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("GUI 自动注册失败：无法调用 RegisterMenuScreensEvent.register()", e);
        }
    }

    // ---------- 反射 / 动态代理辅助 ----------

    private static Method findRegisterMethod(Class<?> eventClass) throws NoSuchMethodException {
        // event.register(MenuType, ScreenConstructor) — 两个形参
        for (Method m : eventClass.getMethods()) {
            if ("register".equals(m.getName()) && m.getParameterCount() == 2) return m;
        }
        throw new NoSuchMethodException(eventClass.getName() + ".register(MenuType, ScreenConstructor)");
    }

    /**
     * 使用 JDK 动态代理创建一个实现 {@code ScreenConstructor} SAM 的实例；
     * 当 Minecraft 调用其单一抽象方法（M, Inventory, Component）→ Screen 时，
     * 代理转发到 {@link #constructScreen(CraftingStationEntry, Object, Inventory, Component)}。
     */
    private static Object createScreenConstructorProxy(Class<?> samClass, CraftingStationEntry entry) {
        return java.lang.reflect.Proxy.newProxyInstance(
                samClass.getClassLoader(),
                new Class<?>[]{ samClass },
                (proxy, method, args) -> {
                    // Object 的方法（equals/hashCode/toString）直接由 Proxy 默认处理
                    if (method.getDeclaringClass() == Object.class) {
                        return switch (method.getName()) {
                            case "toString" -> "QuickRegistration$ScreenConstructorProxy[" + entry + "]";
                            case "hashCode" -> System.identityHashCode(proxy);
                            case "equals"   -> proxy == args[0];
                            default -> null;
                        };
                    }
                    // SAM：(M menu, Inventory inv, Component title) → Screen
                    Object menu  = args[0];
                    Inventory inv = (Inventory) args[1];
                    Component title = (Component) args[2];
                    return constructScreen(entry, menu, inv, title);
                });
    }

    /**
     * 代理分发的实际 Screen 构造逻辑：
     * 优先使用自定义 CraftingStationScreenProvider，否则回退到内置实现。
     */
    private static Screen constructScreen(CraftingStationEntry entry, Object menu,
                                          Inventory inv, Component eventTitle) {
        QuickCraftingMenu qMenu = (QuickCraftingMenu) menu;
        if (entry.screenProvider() != null) {
            CraftingStationScreenProvider<QuickCraftingMenu, ?> provider = entry.screenProvider();
            return castToMenuAccess(provider.create(qMenu, inv, eventTitle));
        }
        GuiStyle style = entry.guiStyle() != null ? entry.guiStyle() : GuiStyle.AUTO;
        CraftingStationScreenProvider<QuickCraftingMenu, QuickCraftingAbstractScreen> builtin =
                QuickCraftingAbstractScreen.builtinProvider(style, entry.background());
        return builtin.create(qMenu, inv, entry.title());
    }

    /**
     * 将自定义 provider 返回的 Screen 声明为同时实现 MenuAccess。
     * 运行期会抛出 ClassCastException 若 Screen 实际未实现 MenuAccess，
     * 这正是 Minecraft 需要 MenuAccess 合约的应有行为。
     */
    @SuppressWarnings("unchecked")
    private static <T> T castToMenuAccess(Object screen) {
        return (T) screen;
    }
}
