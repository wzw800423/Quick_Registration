# Quick Registration — Usage Guide

**Version:** 1.5.5  
**Target:** Minecraft 1.21.1 · NeoForge 21.1.x  
**License:** MIT

---

## 1. Introduction

Quick Registration is a **library mod for NeoForge** that dramatically reduces boilerplate when registering game objects — blocks, items, fluids, creative tabs, and even **custom crafting stations** (workbench-like blocks with your own recipe types).

Instead of writing dozens of `DeferredRegister.create(...).register(name, () -> new XxxBlock(...))` lines for each mod, you use typed **Builder** APIs that:

- Enforce per-category constructor signatures (tools, armors, ores, fuels, etc.).
- Register **block + BlockItem** together (the "create a block, create its item" pattern).
- Generate **language files (en_us / zh_cn) and crafting recipes** via NeoForge's Datagen system.
- Offer an integrated **FluidBuilder** that registers FluidType, source fluid, flowing fluid, LiquidBlock, and BucketItem in a single call.
- Ship a full **RecipeTypeBuilder + CraftingStationBuilder + Slot-based recipe matching** so you can replicate Eternal Guns Workshop-style (永恒枪械工坊:零) multi-stage crafting with zero hand-written `MenuType`, `BlockEntityType`, or `RecipeSerializer` plumbing.

Quick Registration is **multi-mod-safe**: each consuming mod gets its own `QuickRegistrationAPI` instance keyed by `modId`, so registries never collide.

---

## 2. Requirements & Installation

| Component | Version                     |
| --------- | --------------------------- |
| Minecraft | 1.21.1                      |
| NeoForge  | ≥ 21.1.248                  |
| Java      | 21 (both build and runtime) |
| Gradle    | 8.8 (via wrapper)           |

### 2.1 Declare the dependency

Add GitHub Packages as a Maven repository in `build.gradle`. Note that GitHub Packages **always requires authentication**, even for public packages — a Personal Access Token (classic) with at least `read:packages` scope is needed:

```groovy
repositories {
    maven {
        url = uri('https://maven.pkg.github.com/wzw800423/Quick_Registration')
        credentials {
            username = project.findProperty('gpr.user') ?: System.getenv('GITHUB_ACTOR')
            password = project.findProperty('gpr.key')  ?: System.getenv('GITHUB_TOKEN')
        }
    }
    mavenCentral()
}

dependencies {
    // "implementation" — the library classes MUST be on the runtime classpath;
    // "compileOnly" will cause ClassNotFoundException in-game.
    implementation 'com.wzw:quick_registration:1.5.5'
}
```

### 2.2 Declare the mod dependency

In `META-INF/neoforge.mods.toml`:

```toml
[[dependencies."yourmodid"]]
modId = "quick_registration"
type = "required"
versionRange = "[1.5.5,)"
side = "BOTH"
ordering = "NONE"
```

Never mark the dependency `optional` if your code references any `QuickRegistrationAPI` class directly — a missing optional dependency will still throw `ClassNotFoundException`.

### 2.3 Bootstrap the API

Create one static instance per mod and register it in your mod constructor.

```java
@Mod("mymod")
public class MyMod {
    public static final String MOD_ID = "mymod";
    public static final QuickRegistrationAPI REG = QuickRegistrationAPI.create(MOD_ID);

    public MyMod(IEventBus modEventBus) {
        REG.register(modEventBus);      // registers Block, Item, Fluid, FluidType,
                                        // BlockEntityType, MenuType, RecipeType,
                                        // RecipeSerializer, CreativeModeTab DeferredRegisters
    }
}
```

---

## 3. Items

Obtain the item builder via `REG.itemBuilder()`. All methods return a `DeferredItem<T>` — call `.get()` on it (after registration freeze) to retrieve the actual `Item` instance.

### 3.1 Basic items

```java
ItemBuilder ITEMS = REG.itemBuilder();

// Simple stackable item
DeferredItem<Item> RUBY = ITEMS.basic("ruby");

// 64-stack limit is the default. Use properties() for custom settings:
DeferredItem<Item> GEM = ITEMS.basic("rare_gem", new Item.Properties().stacksTo(16));

// Fuel item (NOTE: 1.21 moved burn-time to Data Components;
// the .fuel() method stores the value and reminds you to add
// the FUEL component via NeoForge's AttachCapabilities / ItemProperty events)
DeferredItem<Item> COKE = ITEMS.fuel("coke", 2400);   // 2400 ticks = 1 coal coke burn
```

### 3.2 Tools

Every tool (sword / pickaxe / axe / shovel / hoe) takes a `Tier` and optional `Item.Properties`. In 1.21.1 the `Tier` alone defines attack damage, attack speed, durability, enchantability, and mining level — no extra numeric parameters are required.

```java
DeferredItem<SwordItem>   RUBY_SWORD   = ITEMS.sword("ruby_sword",   ModTiers.RUBY);
DeferredItem<PickaxeItem> RUBY_PICKAXE = ITEMS.pickaxe("ruby_pickaxe", ModTiers.RUBY);
DeferredItem<AxeItem>     RUBY_AXE     = ITEMS.axe("ruby_axe",       ModTiers.RUBY);
DeferredItem<ShovelItem>  RUBY_SHOVEL  = ITEMS.shovel("ruby_shovel", ModTiers.RUBY);
DeferredItem<HoeItem>     RUBY_HOE     = ITEMS.hoe("ruby_hoe",       ModTiers.RUBY);
```

For convenience, `TierHelper.register(...)` is provided to create custom tiers backed by `Tier` records:

```java
public static final Tier RUBY = TierHelper.register(
        "ruby",           // name for Holder lookup
        4,                // harvest level (diamond = 4)
        1800,             // durability
        8.0F,             // mining speed
        3.0F,             // attack damage bonus (tools add this on top of their base)
        14,               // enchantability (gold = 22, iron = 14)
        Tags.Blocks.NEEDS_DIAMOND_TOOL,   // incorrect-tool drop tag
        () -> Ingredient.of(ModItems.RUBY.get())  // repair ingredient
);
```

### 3.3 Armors

1.21.1 `ArmorItem` requires `Holder<ArmorMaterial>` rather than the raw material. Quick Registration provides `ArmorMaterialHelper.register(...)` which returns the `Holder<ArmorMaterial>` directly.

```java
Holder<ArmorMaterial> RUBY_MAT = ArmorMaterialHelper.register(
        "ruby",
        Map.of(ArmorItem.Type.HELMET, 4, ArmorItem.Type.CHESTPLATE, 9,
               ArmorItem.Type.LEGGINGS, 7, ArmorItem.Type.BOOTS, 4),  // defence values
        18,    // enchantability
        SoundEvents.ARMOR_EQUIP_DIAMOND,
        () -> Ingredient.of(ModItems.RUBY.get()),
        List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(MOD_ID, "ruby"))),
        0.1F,  // toughness
        0.0F   // knockback resistance
);

DeferredItem<ArmorItem> RUBY_HELMET     = ITEMS.helmet("ruby_helmet",     RUBY_MAT);
DeferredItem<ArmorItem> RUBY_CHESTPLATE = ITEMS.chestplate("ruby_chestplate", RUBY_MAT);
DeferredItem<ArmorItem> RUBY_LEGGINGS   = ITEMS.leggings("ruby_leggings", RUBY_MAT);
DeferredItem<ArmorItem> RUBY_BOOTS      = ITEMS.boots("ruby_boots",       RUBY_MAT);
```

### 3.4 Food items

```java
FoodProperties APPLE_PIE = new FoodProperties.Builder()
        .nutrition(8).saturationModifier(0.6F).build();

DeferredItem<Item> APPLE_PIE_ITEM = ITEMS.food("apple_pie", APPLE_PIE);
```

---

## 4. Blocks

Use `REG.blockBuilder()`. **Every block registration also registers the corresponding `BlockItem`** under the same id, so you never forget the item.

### 4.1 Basic blocks

```java
BlockBuilder BLOCKS = REG.blockBuilder();

DeferredBlock<Block> RUBY_BLOCK = BLOCKS.basic("ruby_block", 5.0F);  // hardness 5
```

### 4.2 Ore

`ore(name, hardness)` adds `requiresCorrectToolForDrops()` and a sensible strength value. Remember to add loot-table entries via DataProvider or your own `LootModifier` — ores don't drop themselves unless you add Silk Touch.

```java
DeferredBlock<Block> RUBY_ORE        = BLOCKS.ore("ruby_ore", 4.0F);          // overworld ore
DeferredBlock<Block> DEEPSLATE_RUBY_ORE = BLOCKS.ore("deepslate_ruby_ore", 4.5F);
DeferredBlock<Block> NETHER_RUBY_ORE = BLOCKS.ore("nether_ruby_ore", 3.0F);
```

### 4.3 Wood / Stone variants

For every block registered through these helpers, the linked BlockItem is registered automatically. (NOTE: these helpers create `Block` instances; shape-sensitive variants like slabs need a custom class or can be registered via `.custom(name, properties, Block::new)`.)

```java
DeferredBlock<Block> OAK_TABLE    = BLOCKS.table("oak_table", 2.0F, SoundType.WOOD);
DeferredBlock<Block> RUBY_PILLAR  = BLOCKS.pillar("ruby_pillar", 4.0F);
```

### 4.4 Full control

If you need a custom Block subclass, use `.registerBlock(name, factory, properties)` and `.registerBlockItem(name, itemFactory)` manually.

---

## 5. Fluids

The integrated `FluidBuilder` handles the whole chain at once:  
**FluidType → Source Fluid → Flowing Fluid → LiquidBlock → BucketItem.**

All cross-references (getFlowing / getSource / getBucket) are wired with deferred holders, so you never see the chicken-and-egg `NullPointerException` that comes from manual registration.

### 5.1 Presets

Two common configurations are provided. Each preset returns a mutable `FluidType.Properties` that you can further tweak before `.register()`.

```java
FluidBuilder F = REG.fluidBuilder();

// Water-like: density 1000, viscosity 1000, temperature 300, no Lava tag,
// still/flowing textures, no tint, 8-block spread distance, 5 ticks/s.
FluidBuilder.FluidEntry RUBY_WATER = F
        .name("ruby_water")
        .waterLike()
        .register();

// Lava-like: density 100, viscosity 4000, temperature 1300, Lava tag,
// 4-block spread distance, 30 ticks/s, infinite disabled.
FluidBuilder.FluidEntry MOLTEN_RUBY = F
        .name("molten_ruby")
        .lavaLike()
        .register();
```

### 5.2 Full customisation

`properties(Consumer<FluidType.Properties>)` lets you override every knob:

- lightLevel
- density / viscosity / temperature
- canConvertToSource (infinite)
- slopeFindDistance / dropOff / tickRate
- explosionResistance
- supportsBoating / canHydrate / canDrown / canPushEntity / canExtinguish / canConvertToSource

```java
FluidBuilder.FluidEntry BLOOD = F
        .name("blood")
        .properties(p -> p
            .density(1200)
            .viscosity(2000)
            .temperature(309)   // body temperature-ish
            .lightLevel(0)
            .canDrown(true)
        )
        .slopeFindDistance(6)
        .tickRate(10)
        .infinite(false)
        .register();
```

### 5.3 Accessing the registered objects

```java
BLOOD.source()         // DeferredHolder<Fluid, FlowingFluid> — still fluid
BLOOD.flowing()        // DeferredHolder<Fluid, FlowingFluid> — flowing variant
BLOOD.block()          // DeferredBlock<LiquidBlock>          — fluid block
BLOOD.bucket()         // DeferredItem<BucketItem>           — bucket item
BLOOD.fluidType()      // DeferredHolder<FluidType, FluidType>
```

### 5.4 Textures

Quick Registration Datagen emits models that reference these default texture paths. Place your PNG files here:

| Object                    | Texture path                                                                                                           |
| ------------------------- | ---------------------------------------------------------------------------------------------------------------------- |
| Fluid block still+flowing | `assets/<modid>/textures/block/<name>_still.png` and `<name>_flow.png` (see below)                                     |
| Fluid block model         | generated by `DataGenHelper.fluidModels(...)` — parent `neoforge:fluid`, texture field `fluid` bound to `block/<name>` |
| Bucket item               | `assets/<modid>/textures/item/<name>_bucket.png`                                                                       |

NeoForge's fluid renderer uses the two textures and interpolates between them; `neoforge:fluid` is the default block model parent so you don't need custom JSON geometry.

---

## 6. Creative Mode Tabs

```java
CreativeTabBuilder TABS = REG.creativeTabBuilder();

DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS
        .name("main")                           // used in translation key: "itemGroup.mymod.main"
        .title(Component.translatable("itemGroup.mymod.main"))
        .icon(() -> new ItemStack(ModItems.RUBY.get()))
        .displayItems((params, output) -> {
            output.accept(ModItems.RUBY.get());
            output.accept(ModBlocks.RUBY_BLOCK.get());
            output.accept(ModFluids.RUBY_WATER.bucket().get());
            ModBlocks.entries().forEach(b -> output.accept(b.get()));
        })
        .register();
```

Then attach items/blocks to a tab via the builder's `.creativeTab(...)` method, or in the callback above.

---

## 7. Data Generation (Datagen)

All Datagen helpers are channelled through `DataGenHelper.create(GatherDataEvent, modId)` — this ensures providers are registered on the correct `includeServer` / `includeClient` phases.

Register the listener in your mod constructor:

```java
// In MyMod(IEventBus bus)
bus.addListener(MyMod::gatherData);

private static void gatherData(GatherDataEvent event) {
    DataGenHelper.create(event, MyMod.MOD_ID)

        // ── 7.1 Language files ─────────────────────────────────
        .enLang(lang -> {
            lang.item(ModItems.RUBY,        "Ruby");
            lang.block(ModBlocks.RUBY_BLOCK, "Block of Ruby");
            lang.block(ModBlocks.RUBY_ORE,   "Ruby Ore");
            lang.fluid(ModFluids.RUBY_WATER.source(),     "Ruby Water");
            lang.fluidBucket(ModFluids.RUBY_WATER.bucket(), "Ruby Water Bucket");
            lang.fluidType(ModFluids.RUBY_WATER.fluidType(), "Ruby Water");
            lang.creativeTab("main", "My Mod");
            lang.block(ModStations.ARCANE_WORKBENCH.getBlock(), "Arcane Workbench");
        })
        .zhCnLang(lang -> {
            lang.item(ModItems.RUBY,        "红宝石");
            lang.block(ModBlocks.RUBY_BLOCK, "红宝石块");
            lang.creativeTab("main", "我的模组");
        })

        // ── 7.2 Vanilla recipes (crafting table, furnace, etc.) ──
        .recipes(recipes -> {
            recipes.shaped("ruby_block", ModBlocks.RUBY_BLOCK.get())
                    .pattern("###").pattern("###").pattern("###")
                    .define('#', ModItems.RUBY.get())
                    .unlockedBy("has_ruby", ModItems.RUBY.get())
                    .save();

            recipes.shapeless("ruby_from_block", ModItems.RUBY.get(), 9)
                    .requires(ModBlocks.RUBY_BLOCK.get())
                    .unlockedBy("has_ruby_block", ModBlocks.RUBY_BLOCK.get())
                    .save();

            recipes.smelting("ruby_from_ore", ModItems.RUBY.get())
                    .ingredient(ModBlocks.RUBY_ORE.get())
                    .experience(0.7F)
                    .cookingTime(200)
                    .save();
        })

        // ── 7.3 Custom station recipes (see §8) ─────────────────
        .customRecipes(ModRecipes.ARCANE, r -> {
            r.shaped("magic_ruby", ModItems.MAGIC_RUBY.get())
                    .pattern(" R ").pattern("RLR").pattern(" R ")
                    .define('R', ModItems.RUBY.get())
                    .define('L', Items.LAPIS_LAZULI)
                    .save();
        })

        // ── 7.4 Fluid models (blockstate + block model + bucket model) ──
        .fluidModels(fluids -> {
            fluids.register(ModFluids.RUBY_WATER);
            fluids.register(ModFluids.MOLTEN_RUBY);
        });
}
```

### 7.1 Quick Recipe Cheatsheet

| Type                   | Method                              | Notes                                         |
| ---------------------- | ----------------------------------- | --------------------------------------------- |
| Shaped (fixed pattern) | `.shaped(name, result[, count])`    | `.pattern() × N` + `.define(char, item/tag)`  |
| Shapeless              | `.shapeless(name, result[, count])` | `.requires(item/tag[, count])`                |
| Smelting               | `.smelting(name, result)`           | `.ingredient(x).experience(f).cookingTime(t)` |
| Blasting               | `.blasting(name, result)`           | Same fields, 2× smelting speed by convention  |
| Smoking                | `.smoking(name, result)`            | Food only, 2× smelting speed                  |
| Campfire               | `.campfire(name, result)`           | Food only, 3× smelting time                   |
| Stonecutting           | `.stonecutting(name, result)`       | `.ingredient(x)`                              |

**NOTE on `unlockedBy`:** The builder API accepts and stores the condition; Quick Registration translates the "has item" / "has tag" condition into a valid advancement via `RecipeProvider.has(item)`. This is identical semantics to vanilla recipe providers.

### 7.2 What Quick Registration does **NOT** generate

- Block models for ordinary blocks (`blockstates/*.json`, `models/block/*.json`, `models/item/*.json`)
- Block loot tables
- Fluid still/flowing PNG textures (those are pure art assets)

You still author these manually or with a dedicated model-data provider. Quick Registration intentionally skips them to keep model/texture customisation simple (the "place your PNGs at X and reference Y model" workflow is friendlier than fighting a generator).

---

## 8. Custom Crafting Stations & Recipe Types

This is the most powerful subsystem in Quick Registration. It lets you build **workbench-like blocks with dedicated recipe types**, including the multi-stage, slot-based "Eternal Guns Workshop: Zero" (永恒枪械工坊:零) pattern.

The flow is always:

```
RecipeTypeBuilder    → defines the recipe semantics (grid size, matching mode)
     ↓
CraftingStationBuilder → binds a Block + BlockEntity + MenuType + BlockItem to that RecipeType
     ↓
DataGenHelper.customRecipes(...) → writes JSON for that RecipeType
```

### 8.1 Supported recipe-matching modes (`CraftingMode`)

| Mode             | Meaning                                                                                                                |
| ---------------- | ---------------------------------------------------------------------------------------------------------------------- |
| `SHAPED_ONLY`    | Only fixed-character-pattern recipes (vanilla workbench)                                                               |
| `SHAPELESS_ONLY` | Only ingredient-count recipes                                                                                          |
| `BOTH`           | Shaped **and** shapeless recipes share the same RecipeType (serializer dispatches by `recipe_format` JSON field)       |
| `SLOT_BASED`     | Per-slot exact matches: `slot 0 must be receiver, slot 1 must be barrel…`. Used for gun-assembly and ordered crafting. |

### 8.2 Two-stage example: Machining + Gun Assembly

**Step 1 — define the RecipeTypes**

```java
public final class ModRecipes {
    // Stage 1: Machining table (3 columns × 2 rows) — accepts both shaped & shapeless
    public static final QuickCraftingRecipeEntry MACHINING = REG.recipeTypeBuilder()
            .id("machining_table")
            .grid(3, 2)
            .mode(CraftingMode.BOTH)
            .register();

    // Stage 2: Gun assembly table (5 slots × 1 row) — slot-based ordered match
    public static final QuickCraftingRecipeEntry GUN_ASSEMBLY = REG.recipeTypeBuilder()
            .id("gun_assembly_table")
            .grid(5, 1)
            .mode(CraftingMode.SLOT_BASED)
            .register();
}
```

**Step 2 — bind one block per RecipeType**

```java
public final class ModStations {
    public static final CraftingStationEntry MACHINING_TABLE = REG.craftingStationBuilder()
            .name("machining_table")
            .recipe(ModRecipes.MACHINING)
            .strength(3.0F, 8.0F)       // hardness, explosion resistance
            .sound(SoundType.METAL)
            .requiresCorrectToolForDrops()
            .keepInventoryOnBreak(true)  // preserve items in grid when broken
            .creativeTab(() -> ModTabs.MAIN.get())
            .register();

    public static final CraftingStationEntry GUN_ASSEMBLY_TABLE = REG.craftingStationBuilder()
            .name("gun_assembly_table")
            .recipe(ModRecipes.GUN_ASSEMBLY)
            .strength(2.5F, 6.0F)
            .sound(SoundType.ANVIL)
            .requiresCorrectToolForDrops()
            .keepInventoryOnBreak(true)
            .creativeTab(() -> ModTabs.MAIN.get())
            .register();
}
```

Behind the scenes each `.register()` call:

1. Creates a `QuickCraftingBlock` (extends `BaseEntityBlock`, implements `MenuProvider`).
2. Registers a matching `BlockItem` into the item registry.
3. Builds a `BlockEntityType<QuickCraftingBlockEntity>` — stores `rows × cols` grid slots + 1 result slot, persists everything via NBT, and drops all grid stacks when broken (when `keepInventoryOnBreak = true`).
4. Registers a `MenuType<QuickCraftingMenu>` whose `slotsChanged()` callback calls `RecipeManager.getRecipeFor(recipeType, grid, level)` to compute the output stack and syncs it to the client. Shift-clicking the result slot consumes one item from each matched grid slot (including decrementing tag-matched items by one).

**Step 3 — Datagen recipes**

```java
.customRecipes(ModRecipes.MACHINING, r -> {
    // Shaped: 3×2 steel sheet → receiver blank
    r.shaped("ak_receiver", ModItems.AK_RECEIVER.get())
            .pattern("SSS")
            .pattern("S S")
            .pattern("SSS")
            .define('S', ModItems.STEEL_PLATE.get())
            .save();

    // Shapeless: 2 plates + 1 spring = magazine
    r.shapeless("ak_magazine", ModItems.AK_MAGAZINE.get())
            .requires(ModItems.STEEL_PLATE.get(), 2)
            .requires(ModItems.SPRING.get(), 1)
            .save();
})

.customRecipes(ModRecipes.GUN_ASSEMBLY, r -> {
    // Slot-based: each slot index must match an exact item OR a tag
    r.slot("assemble_ak47", ModItems.AK47.get())
            .slot(0, ModItems.AK_RECEIVER.get())                    // exact item
            .slot(1, Tags.Items.AK_BARRELS)                          // tag match
            .slot(2, ModItems.AK_PISTOL_GRIP.get())
            .slot(3, Tags.Items.AK_MAGAZINES)
            .slot(4, Tags.ForgeItems.SCOPES)
            .save();

    // Shared-tag example: STANAG magazines and AR grips fit all AR-platform builds
    r.slot("assemble_m4a1", ModItems.M4A1.get())
            .slot(0, ModItems.M4_RECEIVER.get())
            .slot(1, Tags.Items.M4_BARRELS)
            .slot(2, Tags.Items.AR_PISTOL_GRIPS)
            .slot(3, Tags.Items.STANAG_MAGAZINES)
            .slot(4, Tags.ForgeItems.SCOPES)
            .save();
});
```

Generated JSON for a slot-based recipe:

```json
{
  "type": "mymod:gun_assembly_table",
  "recipe_format": "slot_based",
  "group": "",
  "slots": [
    { "slot": 0, "item": "mymod:ak_receiver" },
    { "slot": 1, "tag":  "c:ak_barrels" },
    { "slot": 2, "item": "mymod:ak_pistol_grip" },
    { "slot": 3, "tag":  "c:ak_magazines" },
    { "slot": 4, "tag":  "c:scopes" }
  ],
  "result": { "item": "mymod:ak47", "count": 1 }
}
```

### 8.3 What you must provide on the client

Quick Registration intentionally does **not** ship screen classes — they are pure rendering (`@OnlyIn(Dist.CLIENT)`), and every pack has a unique visual style. Use the standard `AbstractContainerScreen<QuickCraftingMenu>` registration pattern:

```java
// In your ClientSetup / client bus listener
MenuScreens.register(ModStations.MACHINING_TABLE.menuType().get(),
                     MachiningTableScreen::new);
MenuScreens.register(ModStations.GUN_ASSEMBLY_TABLE.menuType().get(),
                     GunAssemblyScreen::new);
```

See the vanilla `CraftingScreen` for layout inspiration — the slot indices inside `QuickCraftingMenu` are (in order): result slot (0), grid slots (1..rows×cols), player main inventory, player hotbar.

---

## 9. Recipes JSON on-disk layout

All paths are relative to `src/generated/resources` (or `src/main/resources` for hand-authored ones).

```
data/
 └── <modid>/
      ├── recipes/                          ← Vanilla recipes (.recipes in DatagenHelper)
      │    ├── ruby_block.json
      │    └── smelting/ruby_from_ore.json
      └── recipes/                          ← Custom RecipeTypes share the same folder
           ├── machining/ak_receiver.json
           └── gun_assembly/assemble_ak47.json   (type field disambiguates)

assets/<modid>/
 ├── blockstates/                          ← manual OR fluidModels-generated
 ├── models/block/
 ├── models/item/
 ├── textures/block/<name>.png             ← blocks & fluid still textures
 ├── textures/item/<name>.png              ← items & buckets
 └── lang/en_us.json                        ← generated by QuickLangProvider
```

---

## 10. Publishing to Maven Local for offline testing

If you want to test your mod that depends on `quick_registration` without pushing to GitHub Packages, publish locally:

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
cd "E:\dev\Quick Registration"
.\gradlew.bat publishToMavenLocal --no-daemon
```

Then in your consumer mod, add `mavenLocal()` **before** the GitHub Packages repository block. Versions are stored at `~/.m2/repository/com/wzw/quick_registration/`.

---

##  11. Troubleshooting

| Symptom                                                   | Cause                                                                                                                       | Fix                                                                                                                                                                                          |
| --------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `ClassNotFoundException: QuickRegistrationAPI` at runtime | Dependency declared as `compileOnly`                                                                                        | Change to `implementation`                                                                                                                                                                   |
| `ModLoadingException: not a valid mod file`               | Syntax error in `neoforge.mods.toml` (Chinese commas, missing quotes, no space around `=`)                                  | Use English punctuation, space around `=`, quote every string value and version range                                                                                                        |
| `401 Unauthorized` from `publish…GithubRepository`        | PAT invalid / scopes missing / UTF-8 BOM in `~/.gradle/gradle.properties`                                                   | Regenerate PAT (classic, `repo` + `write:packages` + `read:packages`), write file with **no BOM** (`[System.IO.File]::WriteAllText(path, content, [System.Text.UTF8Encoding]::new($false))`) |
| `409 Conflict` from publish                               | That version already has at least one artifact uploaded                                                                     | Bump `mod_version` in `gradle.properties`; optionally delete the half-published version via GitHub UI → Packages → version → Package settings → Delete                                       |
| Fluids don't flow or render pink                          | Still/flowing texture missing or misnamed; `waterLike`/`lavaLike` not set on FluidType.Properties for default render layers | Place `textures/block/<name>_still.png` and `…_flow.png`; verify block model parent is `neoforge:fluid`                                                                                      |
| Custom station GUI opens but recipes never match          | Mixing `RecipeType.CRAFTING` slots with custom RecipeType; menu rebuilds the grid but mismatches shape                      | Always register one RecipeType per grid-size/mode; match the grid dimensions exactly in `grid(r, c)`; check `server.log` for `recipes failed to parse` on load                               |
| `creativeModeTabs registry is frozen` error               | `CreativeTabBuilder.register()` called after mod constructor completes                                                      | Move all `register()` calls to class static initialisers; call `REG.register(bus)` only in the mod constructor                                                                               |

---

## 12. Version history

| Version   | Highlights                                                                                                                                                                                                         |
| --------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| 1.0.0     | Initial public release: BlockBuilder, ItemBuilder, CreativeTabBuilder                                                                                                                                              |
| 1.2.0     | Datagen: QuickLangProvider, QuickRecipeProvider, DataGenHelper                                                                                                                                                     |
| 1.3.0     | FluidBuilder + Fluid Datagen models                                                                                                                                                                                |
| 1.4.0     | Custom RecipeSerializer + shaped/shapeless custom recipe types                                                                                                                                                     |
| **1.5.5** | **Current.** CraftingStationBuilder (Block+BlockEntity+Menu+BlockItem in one call), `CraftingMode.SLOT_BASED` slot-order matching for Eternal Guns Workshop-style multi-stage crafting, customRecipes Datagen API. |

---

*Have a feature request? Open an issue on GitHub at*  
*https://github.com/wzw800423/Quick_Registration/issues*
