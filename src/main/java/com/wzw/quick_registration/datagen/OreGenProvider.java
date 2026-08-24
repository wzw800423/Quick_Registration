package com.wzw.quick_registration.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import com.wzw.quick_registration.api.OreGenBuilder;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * 矿物生成 BiomeModifier JSON 生成器。
 * <p>
 * 为每个 {@link OreGenBuilder.OreGenEntry} 生成一个 BiomeModifier JSON 文件，格式：
 * <pre>{@code
 * // data/<modid>/neoforge/biome_modifier/<name>.json
 * {
 *   "type": "neoforge:add_features",
 *   "biomes": "#minecraft:is_overworld",
 *   "features": ["mymod:ruby_ore_placed"],
 *   "step": "underground_ores"
 * }
 * }</pre>
 * 运行时 NeoForge 会自动加载这些 JSON，把 PlacedFeature 挂到对应生物群系。
 */
public class OreGenProvider implements DataProvider {
    private final PackOutput packOutput;
    private final String modId;
    private final OreGenBuilder oreGenBuilder;

    public OreGenProvider(PackOutput packOutput, String modId, OreGenBuilder oreGenBuilder) {
        this.packOutput = packOutput;
        this.modId = modId;
        this.oreGenBuilder = oreGenBuilder;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> futures = new ArrayList<>();
        for (OreGenBuilder.OreGenEntry entry : oreGenBuilder.getEntries()) {
            JsonObject json = buildBiomeModifier(entry);
            ResourceLocation id = ResourceLocation.tryParse(modId + ":" + entry.name());
            Path path = packOutput.getOutputFolder()
                    .resolve("data")
                    .resolve(modId)
                    .resolve("neoforge")
                    .resolve("biome_modifier")
                    .resolve(id.getPath() + ".json");
            futures.add(DataProvider.saveStable(cache, json, path));
        }
        return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]));
    }

    private JsonObject buildBiomeModifier(OreGenBuilder.OreGenEntry entry) {
        JsonObject root = new JsonObject();
        root.addProperty("type", "neoforge:add_features");
        root.addProperty("biomes", "#" + entry.biomeTag());
        JsonArray features = new JsonArray();
        features.add(modId + ":" + entry.placedFeatureName());
        root.add("features", features);
        root.addProperty("step", "underground_ores");
        return root;
    }

    @Override
    public String getName() {
        return "Ore Generation BiomeModifiers: " + modId;
    }
}
