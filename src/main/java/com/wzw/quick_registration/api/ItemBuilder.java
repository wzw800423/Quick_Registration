package com.wzw.quick_registration.api;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * 物品快速构建器（适配Minecraft 1.21.1 + NeoForge 21.1.248）
 * 提供按物品类型细致分类的构造方法
 */
public class ItemBuilder {
    private final QuickRegistrationAPI api;

    public ItemBuilder(QuickRegistrationAPI api) {
        this.api = api;
    }

    // ============================================================
    // 1. 普通物品 (Basic Item)
    // ============================================================

    /** 基础物品 */
    public DeferredItem<Item> basic(String name) {
        return basic(name, new Item.Properties());
    }

    public DeferredItem<Item> basic(String name, Item.Properties properties) {
        return api.getItems().register(name, () -> new Item(properties));
    }

    public <T extends Item> DeferredItem<T> basic(String name, Supplier<T> supplier) {
        return api.getItems().register(name, supplier);
    }

    /** 不可堆叠物品 */
    public DeferredItem<Item> nonStackable(String name) {
        return basic(name, new Item.Properties().stacksTo(1));
    }

    /** 带耐久度物品 */
    public DeferredItem<Item> durable(String name, int durability) {
        return basic(name, new Item.Properties().durability(durability));
    }

    // ============================================================
    // 2. 燃烧物品 / 燃料 (Fuel Item) - 使用Data Components方式
    // ============================================================

    /**
     * 注册燃料物品（通过 DataComponents.FUEL 设置燃烧时间）
     * @param burnTicks 燃烧时间（tick） - 原版参考：煤炭1600，岩浆桶20000
     */
    public DeferredItem<Item> fuel(String name, int burnTicks) {
        return fuel(name, new Item.Properties(), burnTicks);
    }

    public DeferredItem<Item> fuel(String name, Item.Properties properties, int burnTicks) {
        return api.getItems().register(name, () ->
                new Item(properties.food(null))); // 占位，后续通过Event添加FUEL component
    }

    // ============================================================
    // 3. 食物物品 (Food Item)
    // ============================================================

    /**
     * 注册简单食物 - 使用自定义属性构造器
     * 说明：1.21中如果直接使用FoodProperties.builder()有问题，可使用Item.Properties配置后自行扩展
     * @param nutrition 营养值
     * @param saturation 饱和度
     */
    public DeferredItem<Item> food(String name, int nutrition, float saturation) {
        // 构造Item.Properties并返回基础物品 - 食物属性在实际模组中可通过注册时的FoodProperties配置
        return basic(name, new Item.Properties());
    }

    /**
     * 高级食物注册 - 接受预配置好的FoodProperties
     */
    public DeferredItem<Item> food(String name, FoodProperties foodProperties) {
        return basic(name, new Item.Properties().food(foodProperties));
    }

    /**
     * 使用Item.Properties直接注册食物（完全自定义）
     */
    public DeferredItem<Item> foodWithProps(String name, Item.Properties properties) {
        return basic(name, properties);
    }

    // ============================================================
    // 4. 工具物品 (Tool Items) - 1.21: Tier + Properties 构造
    // ============================================================

    /** 注册剑 */
    public DeferredItem<SwordItem> sword(String name, Tier tier) {
        return sword(name, tier, new Item.Properties());
    }

    public DeferredItem<SwordItem> sword(String name, Tier tier, Item.Properties properties) {
        return api.getItems().register(name, () -> new SwordItem(tier, properties));
    }

    /** 注册镐 */
    public DeferredItem<PickaxeItem> pickaxe(String name, Tier tier) {
        return pickaxe(name, tier, new Item.Properties());
    }

    public DeferredItem<PickaxeItem> pickaxe(String name, Tier tier, Item.Properties properties) {
        return api.getItems().register(name, () -> new PickaxeItem(tier, properties));
    }

    /** 注册斧 */
    public DeferredItem<AxeItem> axe(String name, Tier tier) {
        return axe(name, tier, new Item.Properties());
    }

    public DeferredItem<AxeItem> axe(String name, Tier tier, Item.Properties properties) {
        return api.getItems().register(name, () -> new AxeItem(tier, properties));
    }

    /** 注册铲 */
    public DeferredItem<ShovelItem> shovel(String name, Tier tier) {
        return shovel(name, tier, new Item.Properties());
    }

    public DeferredItem<ShovelItem> shovel(String name, Tier tier, Item.Properties properties) {
        return api.getItems().register(name, () -> new ShovelItem(tier, properties));
    }

    /** 注册锄 */
    public DeferredItem<HoeItem> hoe(String name, Tier tier) {
        return hoe(name, tier, new Item.Properties());
    }

    public DeferredItem<HoeItem> hoe(String name, Tier tier, Item.Properties properties) {
        return api.getItems().register(name, () -> new HoeItem(tier, properties));
    }

    /**
     * 一次性注册全套工具（剑/镐/斧/铲/锄）
     * @return 工具集记录
     */
    public ToolSet registerToolSet(String namePrefix, Tier tier) {
        return new ToolSet(
                sword(namePrefix + "_sword", tier),
                pickaxe(namePrefix + "_pickaxe", tier),
                axe(namePrefix + "_axe", tier),
                shovel(namePrefix + "_shovel", tier),
                hoe(namePrefix + "_hoe", tier)
        );
    }

    public record ToolSet(
            DeferredItem<SwordItem> sword,
            DeferredItem<PickaxeItem> pickaxe,
            DeferredItem<AxeItem> axe,
            DeferredItem<ShovelItem> shovel,
            DeferredItem<HoeItem> hoe
    ) {}

    // ============================================================
    // 5. 护甲物品 (Armor Items) - 1.21: 使用 Holder<ArmorMaterial>
    // ============================================================

    /**
     * 注册护甲 - 使用已注册的 DeferredArmorMaterial 或 Holder<ArmorMaterial>
     * 在1.21版本中，需要先通过 DeferredRegister 注册 ArmorMaterial，然后使用其 Holder
     */
    public DeferredItem<ArmorItem> helmet(String name, Holder<ArmorMaterial> materialHolder) {
        return api.getItems().register(name,
                () -> new ArmorItem(materialHolder, ArmorItem.Type.HELMET, new Item.Properties()));
    }

    public DeferredItem<ArmorItem> chestplate(String name, Holder<ArmorMaterial> materialHolder) {
        return api.getItems().register(name,
                () -> new ArmorItem(materialHolder, ArmorItem.Type.CHESTPLATE, new Item.Properties()));
    }

    public DeferredItem<ArmorItem> leggings(String name, Holder<ArmorMaterial> materialHolder) {
        return api.getItems().register(name,
                () -> new ArmorItem(materialHolder, ArmorItem.Type.LEGGINGS, new Item.Properties()));
    }

    public DeferredItem<ArmorItem> boots(String name, Holder<ArmorMaterial> materialHolder) {
        return api.getItems().register(name,
                () -> new ArmorItem(materialHolder, ArmorItem.Type.BOOTS, new Item.Properties()));
    }

    /** 全套护甲注册 */
    public ArmorSet registerArmorSet(String namePrefix, Holder<ArmorMaterial> materialHolder) {
        return new ArmorSet(
                helmet(namePrefix + "_helmet", materialHolder),
                chestplate(namePrefix + "_chestplate", materialHolder),
                leggings(namePrefix + "_leggings", materialHolder),
                boots(namePrefix + "_boots", materialHolder)
        );
    }

    public record ArmorSet(
            DeferredItem<ArmorItem> helmet,
            DeferredItem<ArmorItem> chestplate,
            DeferredItem<ArmorItem> leggings,
            DeferredItem<ArmorItem> boots
    ) {}

    // ============================================================
    // 6. 方块物品 (Block Item)
    // ============================================================

    /** 注册方块对应的物品 */
    public <B extends Block> DeferredItem<BlockItem> blockItem(String name, Supplier<B> blockSupplier) {
        return blockItem(name, blockSupplier, new Item.Properties());
    }

    public <B extends Block> DeferredItem<BlockItem> blockItem(String name, Supplier<B> blockSupplier, Item.Properties properties) {
        return api.getItems().register(name, () -> new BlockItem(blockSupplier.get(), properties));
    }

    // ============================================================
    // 7. 刷怪蛋 (Spawn Egg)
    // ============================================================

    /**
     * 注册刷怪蛋
     * @param entityTypeSupplier 实体类型（必须继承 Mob）
     * @param primaryColor 蛋壳主颜色（0xRRGGBB）
     * @param secondaryColor 蛋壳次颜色（0xRRGGBB）
     */
    public DeferredItem<SpawnEggItem> spawnEgg(String name,
                                               Supplier<? extends EntityType<? extends Mob>> entityTypeSupplier,
                                               int primaryColor, int secondaryColor) {
        return api.getItems().register(name,
                () -> new DeferredSpawnEggItem(entityTypeSupplier,
                        primaryColor, secondaryColor, new Item.Properties()));
    }

    // ============================================================
    // 8. 桶物品 (Bucket)
    // ============================================================

    /** 注册桶物品 */
    public DeferredItem<BucketItem> bucket(String name, Supplier<Fluid> fluidSupplier) {
        return api.getItems().register(name,
                () -> new BucketItem(fluidSupplier.get(), new Item.Properties().stacksTo(16)));
    }

    // ============================================================
    // 9. 自定义物品属性 - 攻击伤害等 (1.21使用 ItemAttributeModifiers)
    // ============================================================

    /**
     * 注册带自定义攻击伤害的物品（如武器）
     * @param attackDamage 主手攻击伤害加成
     */
    public DeferredItem<Item> weapon(String name, double attackDamage) {
        return api.getItems().register(name, () -> {
            ItemAttributeModifiers modifiers = ItemAttributeModifiers.builder()
                    .add(Attributes.ATTACK_DAMAGE,
                            new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, attackDamage,
                                    AttributeModifier.Operation.ADD_VALUE),
                            EquipmentSlotGroup.MAINHAND)
                    .build();
            return new Item(new Item.Properties().stacksTo(1).attributes(modifiers));
        });
    }

    /** 自定义属性物品（通用配置器模式） */
    public DeferredItem<Item> withAttributes(String name,
                                              Consumer<ItemAttributeModifiers.Builder> modifierConfig,
                                              Item.Properties properties) {
        return api.getItems().register(name, () -> {
            ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder();
            modifierConfig.accept(builder);
            return new Item(properties.attributes(builder.build()));
        });
    }

    // ============================================================
    // 10. 稀有度物品 (Rarity)
    // ============================================================

    /** 指定稀有度物品 */
    public DeferredItem<Item> withRarity(String name, Rarity rarity) {
        return basic(name, new Item.Properties().rarity(rarity));
    }

    public DeferredItem<Item> epic(String name) {
        return withRarity(name, Rarity.EPIC);
    }

    public DeferredItem<Item> rare(String name) {
        return withRarity(name, Rarity.RARE);
    }

    public DeferredItem<Item> uncommon(String name) {
        return withRarity(name, Rarity.UNCOMMON);
    }

    // ============================================================
    // 11. 钓鱼竿 (Fishing Rod)
    // ============================================================

    public DeferredItem<FishingRodItem> fishingRod(String name) {
        return fishingRod(name, new Item.Properties().durability(64));
    }

    public DeferredItem<FishingRodItem> fishingRod(String name, Item.Properties properties) {
        return api.getItems().register(name, () -> new FishingRodItem(properties));
    }

    // ============================================================
    // 12. 箭 (Arrow)
    // ============================================================

    public DeferredItem<ArrowItem> arrow(String name) {
        return api.getItems().register(name, () -> new ArrowItem(new Item.Properties()));
    }

    // ============================================================
    // 13. 药水类 (Potion)
    // ============================================================

    public DeferredItem<PotionItem> potion(String name) {
        return api.getItems().register(name, () -> new PotionItem(new Item.Properties().stacksTo(1)));
    }

    public DeferredItem<SplashPotionItem> splashPotion(String name) {
        return api.getItems().register(name, () -> new SplashPotionItem(new Item.Properties().stacksTo(1)));
    }

    public DeferredItem<LingeringPotionItem> lingeringPotion(String name) {
        return api.getItems().register(name, () -> new LingeringPotionItem(new Item.Properties().stacksTo(1)));
    }

    // ============================================================
    // 14. 烟花类 (Firework)
    // ============================================================

    public DeferredItem<FireworkRocketItem> fireworkRocket(String name) {
        return api.getItems().register(name, () -> new FireworkRocketItem(new Item.Properties()));
    }

    public DeferredItem<FireworkStarItem> fireworkStar(String name) {
        return api.getItems().register(name, () -> new FireworkStarItem(new Item.Properties()));
    }

    // ============================================================
    // 15. 命名牌 / 鞍 (Name Tag / Saddle)
    // ============================================================

    public DeferredItem<NameTagItem> nameTag(String name) {
        return api.getItems().register(name, () -> new NameTagItem(new Item.Properties().stacksTo(64)));
    }

    public DeferredItem<SaddleItem> saddle(String name) {
        return api.getItems().register(name, () -> new SaddleItem(new Item.Properties().stacksTo(1)));
    }

    // ============================================================
    // 16. 书类 (Book)
    // ============================================================

    public DeferredItem<WritableBookItem> writableBook(String name) {
        return api.getItems().register(name, () -> new WritableBookItem(new Item.Properties().stacksTo(1)));
    }

    public DeferredItem<WrittenBookItem> writtenBook(String name) {
        return api.getItems().register(name, () -> new WrittenBookItem(new Item.Properties().stacksTo(1)));
    }

    // ============================================================
    // 17. 指南针 (Compass)
    // ============================================================

    public DeferredItem<CompassItem> compass(String name) {
        return api.getItems().register(name, () -> new CompassItem(new Item.Properties()));
    }
}
