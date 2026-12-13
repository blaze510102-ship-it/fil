package com.example.nearestcompass;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.Identifier;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Config file: config/nearestcompass.json */
public class NearestCompassConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static NearestCompassConfig instance = new NearestCompassConfig();

    /** Search radius in chunks (vanilla /locate uses 100). Lower = faster. */
    public int searchRadiusChunks = 100;
    /** Horizontal distance in blocks at which a structure counts as "visited". */
    public int arrivalDistance = 48;
    /** Automatically look for the next structure after arriving at one. */
    public boolean autoNext = true;
    /** Structure ids to ignore, e.g. "minecraft:buried_treasure" or "somemod:*" for a whole mod. */
    public List<String> excludedStructures = new ArrayList<>();

    public static NearestCompassConfig get() {
        return instance;
    }

    public boolean isExcluded(Identifier id) {
        return excludedStructures.contains(id.toString()) || excludedStructures.contains(id.getNamespace() + ":*");
    }

    public static void load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve("nearestcompass.json");
        try {
            if (Files.exists(path)) {
                try (Reader reader = Files.newBufferedReader(path)) {
                    NearestCompassConfig loaded = GSON.fromJson(reader, NearestCompassConfig.class);
                    if (loaded != null) instance = loaded;
                }
            }
            try (Writer writer = Files.newBufferedWriter(path)) {
                GSON.toJson(instance, writer);
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("[nearestcompass] Could not read/write config, using defaults: " + e);
        }
    }
}
