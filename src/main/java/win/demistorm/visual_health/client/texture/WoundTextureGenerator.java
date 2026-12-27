package win.demistorm.visual_health.client.texture;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import win.demistorm.visual_health.ConfigHelper;
import win.demistorm.visual_health.VisualHealth;
import win.demistorm.visual_health.client.entitymappings.DamageType;
import win.demistorm.visual_health.client.entitymappings.EntityDamageColors;
import win.demistorm.visual_health.client.damagestate.EntityHealthTracker;
import win.demistorm.visual_health.client.damagestate.TintCalculator;
import win.demistorm.visual_health.client.renderer.WoundAssetSelector;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.ToIntFunction;
import java.util.function.Predicate;

import static win.demistorm.visual_health.client.texture.AlphaMaskCache.getOrGenerateAlphaMask;

public class WoundTextureGenerator {

    private WoundTextureGenerator() {}

    private static final Map<String, Identifier> TEXTURE_CACHE = new ConcurrentHashMap<>();
    private static final Map<String, NativeImage> IMAGE_CACHE = new ConcurrentHashMap<>();
    private static final int IDLE_TICKS = 2400;
    private static final int EXPIRY_INTERVAL_TICKS = 200;
    private static final Map<String, Long> LAST_USED = new ConcurrentHashMap<>();
    private static ClientLevel lastLevel;
    private static long lastExpiry;

    private static NativeImage copyNativeImage(NativeImage source) {
        int w = source.getWidth();
        int h = source.getHeight();
        NativeImage copy = new NativeImage(w, h, true);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                copy.setPixel(x, y, source.getPixel(x, y));
            }
        }
        return copy;
    }

    private static final int BASE_TEXTURE_SIZE = 64;
    private static final float GENERIC_WOUND_MIN_OPACITY = 0.30f;
    private static final float GENERIC_WOUND_MAX_OPACITY = 0.50f;
    private static final float WEAPON_WOUND_MIN_OPACITY = 0.70f;
    private static final float WEAPON_WOUND_MAX_OPACITY = 1.00f;

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private String category;
        private LivingEntity entity;
        private String ownerId;
        private int damageTier;
        private Identifier texture;
        private DamageType[] damageTypes;
        private Long seed;
        private ToIntFunction<DamageType> tintProvider;
        private Boolean transparent;
        private Predicate<DamageType> stampFilter;
        private float densityMultiplier = 1.0f;
        private Float opacityMultiplier;
        private boolean textureInKey;

        private Builder() {}

        public Builder category(String category) { this.category = category; return this; }
        public Builder entity(LivingEntity entity) { this.entity = entity; return this; }
        public Builder ownerId(String ownerId) { this.ownerId = ownerId; return this; }
        public Builder damageTier(int damageTier) { this.damageTier = damageTier; return this; }
        public Builder texture(Identifier texture) { this.texture = texture; return this; }
        public Builder damageTypes(DamageType[] damageTypes) { this.damageTypes = damageTypes; return this; }
        public Builder seed(long seed) { this.seed = seed; return this; }
        public Builder tint(ToIntFunction<DamageType> tintProvider) { this.tintProvider = tintProvider; return this; }
        public Builder composite() {
            transparent = false;
            return this;
        }
        public Builder transparent() {
            transparent = true;
            return this;
        }
        public Builder stampFilter(Predicate<DamageType> filter) { this.stampFilter = filter; return this; }
        public Builder densityMultiplier(float densityMultiplier) { this.densityMultiplier = densityMultiplier; return this; }
        public Builder opacityMultiplier(float opacityMultiplier) { this.opacityMultiplier = opacityMultiplier; return this; }

        public Identifier generate() {
            resolveDefaults();
            long now = expireIdle();

            String cacheKey = WoundTextureGenerator.buildCacheKey(
                    category, ownerId, texture, damageTier, damageTypes, textureInKey);

            Identifier cached = TEXTURE_CACHE.get(cacheKey);
            if (cached != null) {
                touch(cacheKey, now);
                return cached;
            }

            try {
                String dynamicPath = WoundTextureGenerator.buildDynamicPath(
                        category, ownerId, texture, damageTier, damageTypes, textureInKey);

                if (transparent) {
                    return generateOverlay(cacheKey, dynamicPath);
                } else {
                    return generateComposited(cacheKey, dynamicPath);
                }
            } catch (Exception e) {
                VisualHealth.LOGGER.error("Failed to generate {} texture: {}",
                        transparent ? "overlay" : "composited", e.getMessage(), e);
                return null;
            }
        }

        private void resolveDefaults() {
            boolean shared = false;
            if (entity != null) {
                if (damageTypes == null)
                    damageTypes = WoundTextureGenerator.buildDamageTypesFromTracker(entity.getId(), damageTier);
                EntityDamageColors.DamageOverride override = EntityDamageColors.getOverride(entity);
                String sharedId = ConfigHelper.INSTANCE.performanceMode ? sharedOwnerId(entity, override) : null;
                if (sharedId != null) {
                    ownerId = sharedId;
                    seed = (long) sharedId.hashCode();
                    shared = true;
                }
                if (ownerId == null) ownerId = "e" + entity.getId();
                if (seed == null) seed = entity.getUUID().getLeastSignificantBits();
                if (tintProvider == null)
                    tintProvider = type -> TintCalculator.getTintForDamageType(type, entity);
                if (opacityMultiplier == null)
                    opacityMultiplier = EntityDamageColors.opacityOf(override);
            }
            if (stampFilter == null) stampFilter = type -> true;
            if (seed == null) seed = 0L;
            if (transparent == null) transparent = false;
            if (opacityMultiplier == null) opacityMultiplier = 1.0f;
            textureInKey = !transparent || shared;
        }

        @Nullable
        private NativeImage findPreviousTierCopy(int w, int h) {
            if (damageTier <= 1 || damageTypes.length <= 1) return null;

            DamageType[] prevTypes = Arrays.copyOf(damageTypes, damageTypes.length - 1);
            String prevKey = WoundTextureGenerator.buildCacheKey(
                    category, ownerId, texture, damageTier - 1, prevTypes, textureInKey);

            NativeImage prevImage = IMAGE_CACHE.get(prevKey);
            if (prevImage == null || prevImage.getWidth() != w || prevImage.getHeight() != h) {
                return null;
            }

            VisualHealth.LOGGER.debug("Incremental tier stamping for {} tier {} (reusing tier {})",
                    ownerId, damageTier, damageTier - 1);
            return copyNativeImage(prevImage);
        }

        private Identifier generateComposited(String cacheKey, String dynamicPath) {
            NativeImage baseImage = SkinTextureReader.readTexture(texture);
            if (baseImage == null) {
                VisualHealth.LOGGER.debug("Failed to load base texture {} for compositing", texture);
                return null;
            }

            try {
                Identifier animated = GameTextures.registerAnimated(texture, cacheKey, dynamicPath, baseImage,
                        (canvas, width, height, cellGrid) -> stampWounds(canvas, width, height, cellGrid,
                                seed, damageTypes, tintProvider, stampFilter, densityMultiplier, opacityMultiplier, 0));
                if (animated != null) return animated;

                int w = baseImage.getWidth();
                int h = baseImage.getHeight();
                boolean[][] alphaMask = getOrGenerateAlphaMask(texture);
                boolean[] cellGrid = AlphaMaskCache.getOrGenerateCellGrid(texture);

                NativeImage incrementalCanvas = findPreviousTierCopy(w, h);
                NativeImage canvas;
                int startTier;

                if (incrementalCanvas != null) {
                    canvas = incrementalCanvas;
                    startTier = damageTypes.length - 1;
                } else {
                    canvas = new NativeImage(w, h, true);
                    for (int y = 0; y < h; y++) {
                        for (int x = 0; x < w; x++) {
                            canvas.setPixel(x, y, baseImage.getPixel(x, y));
                        }
                    }
                    startTier = 0;
                }

                return stampAndRegister(canvas, w, h, alphaMask, cellGrid, baseImage,
                        seed, damageTypes, tintProvider, stampFilter,
                        densityMultiplier, opacityMultiplier, cacheKey, dynamicPath, startTier);
            } finally {
                baseImage.close();
            }
        }

        private Identifier generateOverlay(String cacheKey, String dynamicPath) {
            TextureSize texSize = AlphaMaskCache.getOrGenerateTextureSize(texture);
            int w = texSize != null ? texSize.width() : 64;
            int h = texSize != null ? texSize.height() : 64;

            boolean[] cellGrid = texture != null ? AlphaMaskCache.getOrGenerateCellGrid(texture) : null;

            NativeImage incrementalCanvas = findPreviousTierCopy(w, h);
            NativeImage canvas;
            int startTier;

            if (incrementalCanvas != null) {
                canvas = incrementalCanvas;
                startTier = damageTypes.length - 1;
            } else {
                canvas = new NativeImage(w, h, true);
                for (int y = 0; y < h; y++) {
                    for (int x = 0; x < w; x++) {
                        canvas.setPixel(x, y, 0x00000000);
                    }
                }
                startTier = 0;
            }

            boolean[][] alphaMask = texture != null ? getOrGenerateAlphaMask(texture) : null;

            return stampAndRegister(canvas, w, h, alphaMask, cellGrid, null,
                    seed, damageTypes, tintProvider, stampFilter,
                    densityMultiplier, opacityMultiplier, cacheKey, dynamicPath, startTier);
        }
    }

    private static String buildCacheKey(String category, String ownerId,
                                        Identifier texture, int tier,
                                        DamageType[] types, boolean textureInKey) {
        StringBuilder sb = new StringBuilder();
        sb.append(category);
        if (textureInKey && texture != null) {
            sb.append("_").append(SkinTextureReader.normalizeForCache(texture));
        }
        sb.append("_").append(ownerId);
        sb.append("_tier").append(tier);
        for (DamageType type : types) {
            sb.append("_").append(type.name());
        }
        return sb.toString();
    }

    private static String buildDynamicPath(String category, String ownerId,
                                           Identifier texture, int tier,
                                           DamageType[] types, boolean textureInKey) {
        String ownerPath = ownerId.replace(':', '_').replace('-', '_');
        StringBuilder sb = new StringBuilder("dynamic/").append(category).append('/').append(ownerPath).append('/');
        if (textureInKey && texture != null) {
            sb.append(SkinTextureReader.normalizeForCache(texture).getPath().replace('/', '_')).append("_tier").append(tier);
        } else {
            sb.append("tier").append(tier);
        }
        for (DamageType type : types) {
            sb.append('_').append(type.getFolderName());
        }
        return sb.toString();
    }

    @Nullable
    private static String sharedOwnerId(LivingEntity entity, @Nullable EntityDamageColors.DamageOverride override) {
        Identifier typeId = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        if (typeId == null) return null;
        String look = override == null ? ""
                : "_c" + Integer.toHexString(override.tintColor() & 0xFFFFFF) + "_o" + Math.round(override.opacity() * 100f);
        return sharedOwnerId(typeId.toString(), entity.getUUID().hashCode(), ConfigHelper.INSTANCE.performanceVariants, look);
    }

    static String sharedOwnerId(String typeId, int uuidHash, int variants, String look) {
        return "t" + typeId + "_v" + Math.floorMod(uuidHash, Math.max(1, variants)) + look;
    }

    private static DamageType[] buildDamageTypesFromTracker(int entityId, int damageTier) {
        DamageType[] types = new DamageType[damageTier];
        for (int tier = 0; tier < damageTier; tier++) {
            types[tier] = EntityHealthTracker.getDamageTypeForTier(entityId, tier + 1);
        }
        return types;
    }

    private static void stampWounds(
            NativeImage canvas,
            int width, int height,
            boolean[] cellGrid,
            long seed,
            DamageType[] damageTypes,
            ToIntFunction<DamageType> tintProvider,
            Predicate<DamageType> stampFilter,
            float densityMultiplier,
            float opacityMultiplier,
            int startTier) {

        int maxTiers = ConfigHelper.INSTANCE.damageTierCount;
        double areaScale = (width * height) / (double) (BASE_TEXTURE_SIZE * BASE_TEXTURE_SIZE);
        int densityPercent = ConfigHelper.INSTANCE.woundDensityPercentage;
        int baseWoundsPerTier = (densityPercent * 115) / 100;
        int woundsPerTier = (int) (baseWoundsPerTier * areaScale * 5.0 / maxTiers * densityMultiplier);
        int gridCols = width / 8;

        VisualHealth.LOGGER.debug("Stamping {}x{} texture ({} tiers, {} wounds/tier, area scale: {})",
                width, height, damageTypes.length, woundsPerTier, String.format("%.2f", areaScale));

        int woundIndex = 0;

        for (int tier = startTier; tier < damageTypes.length; tier++) {
            DamageType damageType = damageTypes[tier];

            if (!stampFilter.test(damageType)) {
                continue;
            }

            long tierSeed = seed;
            for (int t = 0; t <= tier; t++) {
                tierSeed = tierSeed * 31 + damageTypes[t].name().hashCode();
            }
            Random tierRandom = new Random(tierSeed);

            int[] tierCells = WoundTextureUtils.shuffleGrid(width, height, tierRandom);

            int woundTint = tintProvider.applyAsInt(damageType);

            for (int i = 0; i < woundsPerTier; i++) {
                try {
                    Identifier woundAssetId = WoundAssetSelector.getRandomWoundTexture(damageType, tierRandom);

                    NativeImage woundAsset = WoundAssetSelector.getCachedWoundAsset(woundAssetId);
                    if (woundAsset == null) continue;

                    int[] position = WoundTextureUtils.getFuzzyGridPosition(width, height,
                            woundAsset.getWidth(), woundAsset.getHeight(),
                            tierCells, i, tierRandom);

                    if (cellGrid != null && !WoundTextureUtils.isWoundVisible(
                            cellGrid, gridCols, position[0], position[1],
                            woundAsset.getWidth(), woundAsset.getHeight())) {
                        continue;
                    }

                    float opacity = getWoundOpacity(damageType, tierRandom) * opacityMultiplier;
                    WoundTextureUtils.stampTexture(canvas, woundAsset, woundTint,
                            position[0], position[1], opacity);

                    VisualHealth.LOGGER.debug("Stamped wound {} (tier {}, {}, opacity: {}) at ({}, {})",
                            ++woundIndex, tier + 1, damageType, String.format("%.0f%%", opacity * 100), position[0], position[1]);

                } catch (Exception e) {
                    VisualHealth.LOGGER.error("Failed to stamp wound texture: {}", e.getMessage(), e);
                }
            }
        }
    }

    private static Identifier stampAndRegister(
            NativeImage canvas,
            int width, int height,
            boolean[][] alphaMask,
            boolean[] cellGrid,
            NativeImage originalImage,
            long seed,
            DamageType[] damageTypes,
            ToIntFunction<DamageType> tintProvider,
            Predicate<DamageType> stampFilter,
            float densityMultiplier,
            float opacityMultiplier,
            String cacheKey,
            String dynamicTexturePath,
            int startTier) {

        stampWounds(canvas, width, height, cellGrid, seed, damageTypes,
                tintProvider, stampFilter, densityMultiplier, opacityMultiplier, startTier);

        if (alphaMask != null) {
            AlphaMaskCache.applyAlphaMaskToTexture(canvas, alphaMask, originalImage);
        }

        var textureManager = Minecraft.getInstance().getTextureManager();
        Identifier dynamicTextureId = Identifier.fromNamespaceAndPath("visualhealth", dynamicTexturePath);

        DynamicTexture texture = new DynamicTexture(dynamicTextureId::toString, canvas);
        textureManager.register(dynamicTextureId, texture);

        cacheResult(cacheKey, dynamicTextureId, canvas);

        return dynamicTextureId;
    }

    static void cacheResult(String cacheKey, Identifier textureId, NativeImage canvas) {
        TEXTURE_CACHE.put(cacheKey, textureId);
        IMAGE_CACHE.put(cacheKey, canvas);
        LAST_USED.put(cacheKey, currentGameTick());
    }

    private static long currentGameTick() {
        var level = Minecraft.getInstance().level;
        return level != null ? level.getGameTime() : 0L;
    }

    private static void touch(String cacheKey, long now) {
        Long last = LAST_USED.get(cacheKey);
        if (last == null || last != now) LAST_USED.put(cacheKey, now);
    }

    private static long expireIdle() {
        Minecraft client = Minecraft.getInstance();
        ClientLevel level = client.level;
        if (level == null) return 0L;
        long now = level.getGameTime();

        if (level != lastLevel) {
            lastLevel = level;
            lastExpiry = now;
            LAST_USED.replaceAll((key, tick) -> now);
        }
        if (now - lastExpiry < EXPIRY_INTERVAL_TICKS) return now;
        lastExpiry = now;

        var textureManager = client.getTextureManager();
        int expired = 0;
        for (Map.Entry<String, Long> entry : LAST_USED.entrySet()) {
            if (now - entry.getValue() < IDLE_TICKS) continue;

            String key = entry.getKey();
            LAST_USED.remove(key);
            Identifier id = TEXTURE_CACHE.remove(key);
            IMAGE_CACHE.remove(key);
            if (id != null) {
                try { textureManager.release(id); } catch (Exception ignored) {}
            }
            expired++;
        }

        if (expired > 0) {
            VisualHealth.LOGGER.debug("Expired {} idle texture cache entries", expired);
        }
        return now;
    }

    public static void clearEntityTiers(int entityId, int minTier, int maxTier) {
        List<String> keysToRemove = new ArrayList<>();

        for (String key : TEXTURE_CACHE.keySet()) {
            if (isEntityKey(key, entityId)) {
                int tier = extractTier(key);
                if (tier >= minTier && tier <= maxTier) {
                    keysToRemove.add(key);
                }
            }
        }

        var textureManager = Minecraft.getInstance().getTextureManager();
        int cleared = 0;
        for (String key : keysToRemove) {
            Identifier loc = TEXTURE_CACHE.remove(key);
            IMAGE_CACHE.remove(key);
            LAST_USED.remove(key);
            if (loc != null) {
                try { textureManager.release(loc); } catch (Exception ignored) {}
            }
            cleared++;
        }

        if (cleared > 0) {
            VisualHealth.LOGGER.debug("Cleared {} texture cache entries for entity ID {} (tiers {}-{})",
                    cleared, entityId, minTier, maxTier);
        }
    }

    private static boolean isEntityKey(String key, int entityId) {
        return key.contains("_e" + entityId + "_tier");
    }

    private static int extractTier(String key) {
        int tierIdx = key.indexOf("_tier");
        if (tierIdx == -1) return -1;
        int tierStart = tierIdx + 5;
        int tierEnd = key.indexOf("_", tierStart);
        if (tierEnd == -1) tierEnd = key.length();
        try {
            return Integer.parseInt(key.substring(tierStart, tierEnd));
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    public static void clearAllCaches() {
        int cacheSize = TEXTURE_CACHE.size();

        var textureManager = Minecraft.getInstance().getTextureManager();
        for (Identifier loc : TEXTURE_CACHE.values()) {
            try { textureManager.release(loc); } catch (Exception ignored) {}
        }

        TEXTURE_CACHE.clear();
        IMAGE_CACHE.clear();
        LAST_USED.clear();

        AlphaMaskCache.clearAllCaches();

        if (cacheSize > 0) {
            VisualHealth.LOGGER.info("Cleared {} texture cache entries on resource reload", cacheSize);
        }
    }

    public static void clearTextureCaches() {
        int cacheSize = TEXTURE_CACHE.size();

        var textureManager = Minecraft.getInstance().getTextureManager();
        for (Identifier loc : TEXTURE_CACHE.values()) {
            try { textureManager.release(loc); } catch (Exception ignored) {}
        }

        TEXTURE_CACHE.clear();
        IMAGE_CACHE.clear();
        LAST_USED.clear();

        if (cacheSize > 0) {
            VisualHealth.LOGGER.info("Cleared {} texture cache entries on config change", cacheSize);
        }
    }

    private static float getWoundOpacity(DamageType damageType, Random random) {
        if (damageType == DamageType.GENERIC) {
            return GENERIC_WOUND_MIN_OPACITY + random.nextFloat() * (GENERIC_WOUND_MAX_OPACITY - GENERIC_WOUND_MIN_OPACITY);
        }
        return WEAPON_WOUND_MIN_OPACITY + random.nextFloat() * (WEAPON_WOUND_MAX_OPACITY - WEAPON_WOUND_MIN_OPACITY);
    }

    public static void saveAllCachedTextures() {
        java.io.File outputDir = new java.io.File("VHDamage");
        if (!outputDir.exists()) {
            outputDir.mkdirs();
        }

        int savedCount = 0;
        for (Map.Entry<String, NativeImage> entry : IMAGE_CACHE.entrySet()) {
            String filename = entry.getKey().replaceAll("[^a-zA-Z0-9_-]", "_") + ".png";
            java.io.File outputFile = new java.io.File(outputDir, filename);

            try {
                entry.getValue().writeToFile(outputFile);
                savedCount++;
            } catch (Exception e) {
                VisualHealth.LOGGER.error("Failed to save texture {}: {}", filename, e.getMessage());
            }
        }

        VisualHealth.LOGGER.info("Saved {} texture(s) to VHDamage directory", savedCount);
    }
}
