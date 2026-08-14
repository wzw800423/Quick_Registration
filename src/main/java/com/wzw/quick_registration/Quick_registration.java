package com.wzw.quick_registration;

import com.mojang.logging.LogUtils;
import com.wzw.quick_registration.datagen.DataGenHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;

// The value here should match an entry in the META-INF/neoforge.mods.toml file
@Mod(Quick_registration.MOD_ID)
public class Quick_registration {
    // Define mod id in a common place for everything to reference
    public static final String MOD_ID = "quick_registration";
    // Directly reference a slf4j logger
    private static final Logger LOGGER = LogUtils.getLogger();


    // The constructor for the mod class is the first code that is run when your mod is loaded.
    // FML will recognize some parameter types like IEventBus or ModContainer and pass them in automatically.
    public Quick_registration(IEventBus modEventBus, ModContainer modContainer) {
        // Register the commonSetup method for modloading
        modEventBus.addListener(this::commonSetup);



        // Register ourselves for server and other game events we are interested in.
        // Note that this is necessary if and only if we want *this* class (Quick_registration) to respond directly to events.
        // Do not add this line if there are no @SubscribeEvent-annotated functions in this class, like onServerStarting() below.
        NeoForge.EVENT_BUS.register(this);

        // Register the item to a creative tab
        modEventBus.addListener(this::addCreative);

        // 注册数据生成器（Datagen）
        modEventBus.addListener(Quick_registration::gatherData);

        // Register our mod's ModConfigSpec so that FML can create and load the config file for us
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        // Some common setup code
        LOGGER.info("HELLO FROM COMMON SETUP");

        if (Config.logDirtBlock) LOGGER.info("DIRT BLOCK >> {}", BuiltInRegistries.BLOCK.getKey(Blocks.DIRT));

        LOGGER.info(Config.magicNumberIntroduction + Config.magicNumber);

        Config.items.forEach((item) -> LOGGER.info("ITEM >> {}", item.toString()));
    }

    // Add the example block item to the building blocks tab
    private void addCreative(BuildCreativeModeTabContentsEvent event) {

    }

    /**
     * 数据生成入口（Datagen）
     * 运行 ./gradlew runData 生成数据到 src/generated/resources
     * 
     * 库模组本身没有物品/方块，此处仅演示用法
     * 其他模组可参考此方法使用 DataGenHelper
     */
    public static void gatherData(GatherDataEvent event) {
        DataGenHelper.create(event, MOD_ID)
                .enLang(lang -> {
                    // 示例：库模组没有自己的物品，这里展示如何使用
                    // lang.item(ModItems.RUBY, "Ruby");
                    // lang.block(ModBlocks.RUBY_BLOCK, "Ruby Block");
                    // lang.creativeTab("ruby_group", "Ruby Mod");
                })
                .zhCnLang(lang -> {
                    // lang.item(ModItems.RUBY, "红宝石");
                    // lang.block(ModBlocks.RUBY_BLOCK, "红宝石块");
                })
                // 生成 blockstates/*.json + models/block/*.json
                // 材质 PNG 需手动放在 assets/<modid>/textures/block/ 下
                .blockStates(states -> {
                    // states.simpleBlockWithItem(ModBlocks.RUBY_BLOCK);              // 六面同纹理
                    // states.cubeColumnWithItem(ModBlocks.RUBY_PILLAR, "ruby_pillar_top", "ruby_pillar_side"); // 柱子
                    // states.fullBlockSet(ModBlocks.RUBY_SET, "ruby_block");          // 全套变体
                })
                // 生成 models/item/*.json
                // 材质 PNG 需手动放在 assets/<modid>/textures/item/ 下
                .itemModels(models -> {
                    // models.basicItem(ModItems.RUBY);                   // 普通物品
                    // models.handheld(ModItems.RUBY_SWORD);               // 工具
                    // models.spawnEgg(ModItems.ZOMBIE_SPAWN_EGG);          // 刷怪蛋
                    // models.blockItem(ModItems.RUBY_BLOCK_ITEM);         // 方块物品
                });
    }

    // You can use SubscribeEvent and let the Event Bus discover methods to call
    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        // Do something when the server starts
        LOGGER.info("HELLO from server starting");
    }

    // You can use EventBusSubscriber to automatically register all static methods in the class annotated with @SubscribeEvent
    // 1.21.1 中 bus 参数已过时，CLIENT 端事件使用默认配置即可
    @EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT)
    public static class ClientModEvents {
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            // Some client setup code
            LOGGER.info("HELLO FROM CLIENT SETUP");
            LOGGER.info("MINECRAFT NAME >> {}", Minecraft.getInstance().getUser().getName());
        }
    }
}
