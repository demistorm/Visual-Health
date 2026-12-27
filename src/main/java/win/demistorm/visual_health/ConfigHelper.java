package win.demistorm.visual_health;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import win.demistorm.visual_health.client.entitymappings.DamageTypeOverrides;
import win.demistorm.visual_health.client.texture.TextureFilterOverrides;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ConfigHelper {

    public enum DamageColor {
        RED,
        BLACK,
        WHITE
    }

    public enum PlayerDamage {
        ON,
        OFF,
        ONLY
    }

    public static final class Data {
        public int woundDensityPercentage = 50;
        public int damageTierCount = 5;

        public boolean damagePassiveMobs = true;
        public boolean damageVillagers = false;
        public PlayerDamage playerDamage = PlayerDamage.ON;
        public boolean drawOnOptifineEmissives = false;
        public boolean playerSampledDamage = false;
        public DamageColor damageColor = DamageColor.RED;
        public boolean performanceMode = false;
        public int performanceVariants = 1;

        public Map<String, String> colorOverrides = defaultOverrides();
        public Map<String, String> damageTypeOverrides = DamageTypeOverrides.defaults();
        public Map<String, String> textureFilterOverrides = TextureFilterOverrides.defaults();
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_DIR = Path.of("config");
    private static final Path CONFIG_FILE = CONFIG_DIR.resolve("visualhealth.json");

    public static final Data INSTANCE = new Data();

    public static Map<String, String> defaultOverrides() {
        Map<String, String> overrides = new LinkedHashMap<>();
        overrides.put("minecraft:zombie", "CUSTOM:863B22");
        overrides.put("minecraft:enderman", "EMISSIVE:D080FF");
        overrides.put("minecraft:skeleton*", "CUSTOM:776E65");
        overrides.put("#minecraft:example", "CUSTOM:0000FF");
        overrides.put("name:Bob", "CUSTOM:9F0000");
        overrides.put("uuid:00000000-0000-0000-0000-000000000000", "EMISSIVE:000000");
        return overrides;
    }

    private static String toJson(Data d) {
        return GSON.toJson(d);
    }

    private static Data fromJson(String js) {
        return GSON.fromJson(js, Data.class);
    }

    public static void loadOrCreate() {
        Data loaded = read();
        write(loaded);
        copyInto(loaded);
        win.demistorm.visual_health.client.entitymappings.EntityDamageColors.applyUserOverrides(INSTANCE.colorOverrides);
        DamageTypeOverrides.apply(INSTANCE.damageTypeOverrides);
        TextureFilterOverrides.apply(INSTANCE.textureFilterOverrides);
        VisualHealth.LOGGER.info("Visual Health config loaded: {}% wound density, {} tiers, passive mobs: {}, villagers: {}, players: {}, color: {}",
                INSTANCE.woundDensityPercentage, INSTANCE.damageTierCount, INSTANCE.damagePassiveMobs, INSTANCE.damageVillagers, INSTANCE.playerDamage, INSTANCE.damageColor);
    }

    private static Data read() {
        try {
            if (Files.exists(CONFIG_FILE)) {
                String json = Files.readString(CONFIG_FILE);
                Data loaded = fromJson(json);
                if (loaded == null) {
                    return new Data();
                }
                applyLegacyPlayerDamage(loaded, json);
                loaded.damageTypeOverrides = DamageTypeOverrides.normalize(loaded.damageTypeOverrides);
                loaded.textureFilterOverrides = TextureFilterOverrides.normalize(loaded.textureFilterOverrides);
                return loaded;
            }
        } catch (IOException e) {
            VisualHealth.LOGGER.error("Failed to read Visual Health config, using defaults", e);
        }
        return new Data();
    }

    // (TEMP) Probably remove this in a year or so when all players have likely updated already
    private static void applyLegacyPlayerDamage(Data data, String json) {
        JsonElement element = JsonParser.parseString(json);
        if (!element.isJsonObject()) {
            return;
        }
        JsonObject object = element.getAsJsonObject();
        if (data.playerDamage == null) {
            data.playerDamage = PlayerDamage.ON;
        }
        if (object.has("playerDamage") || (!object.has("damagePlayers") && !object.has("playerDamageOnly"))) {
            return;
        }
        if (legacyFlag(object, "playerDamageOnly", false)) {
            data.playerDamage = PlayerDamage.ONLY;
        } else {
            data.playerDamage = legacyFlag(object, "damagePlayers", true) ? PlayerDamage.ON : PlayerDamage.OFF;
        }
    }

    private static boolean legacyFlag(JsonObject object, String key, boolean fallback) {
        JsonElement element = object.get(key);
        return element != null && element.isJsonPrimitive() ? element.getAsBoolean() : fallback;
    }

    public static void write(Data d) {
        try {
            Files.createDirectories(CONFIG_DIR);
            Files.writeString(CONFIG_FILE, toJson(d));
            VisualHealth.LOGGER.debug("Visual Health config saved");
        } catch (IOException e) {
            VisualHealth.LOGGER.error("Failed to write Visual Health config", e);
        }
    }

    private static void copyInto(Data from) {
        ConfigHelper.INSTANCE.woundDensityPercentage = from.woundDensityPercentage;
        ConfigHelper.INSTANCE.damageTierCount = Math.max(2, Math.min(10, from.damageTierCount));
        ConfigHelper.INSTANCE.damagePassiveMobs = from.damagePassiveMobs;
        ConfigHelper.INSTANCE.damageVillagers = from.damageVillagers;
        ConfigHelper.INSTANCE.playerDamage = from.playerDamage;
        ConfigHelper.INSTANCE.drawOnOptifineEmissives = from.drawOnOptifineEmissives;
        ConfigHelper.INSTANCE.playerSampledDamage = from.playerSampledDamage;
        ConfigHelper.INSTANCE.damageColor = from.damageColor;
        ConfigHelper.INSTANCE.performanceMode = from.performanceMode;
        ConfigHelper.INSTANCE.performanceVariants = Math.max(1, Math.min(10, from.performanceVariants));
        ConfigHelper.INSTANCE.colorOverrides = new LinkedHashMap<>(from.colorOverrides);
        ConfigHelper.INSTANCE.damageTypeOverrides = new LinkedHashMap<>(from.damageTypeOverrides);
        ConfigHelper.INSTANCE.textureFilterOverrides = new LinkedHashMap<>(from.textureFilterOverrides);
    }

    public static void save() {
        write(INSTANCE);
    }

    public static void clearTextureCaches() {
        win.demistorm.visual_health.client.texture.WoundTextureGenerator.clearTextureCaches();
        win.demistorm.visual_health.client.texture.SkinColorSampler.clearCache();
        win.demistorm.visual_health.client.renderer.WoundAssetSelector.cleanup();
        VisualHealth.LOGGER.info("Visual Health texture caches cleared on config change (damage history preserved)");
    }
}
