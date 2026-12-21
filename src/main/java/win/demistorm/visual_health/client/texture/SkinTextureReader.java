package win.demistorm.visual_health.client.texture;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
//? if <1.21.2 {
/*import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.texture.HttpTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.server.packs.resources.Resource;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.opengl.GL11;
*///?}
import win.demistorm.visual_health.VisualHealth;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
//? if <1.21.2 {
/*import java.io.FileInputStream;
import java.util.Optional;
*///?} else {
import java.io.InputStream;
//?}

// Reads the pixels of player skins and textures other mods registered
public final class SkinTextureReader {

    private SkinTextureReader() {
    }

    private static final Map<Identifier, NativeImage> CACHE = new ConcurrentHashMap<>();
    private static final int RETRY_DELAY_TICKS = 20;
    private static final Map<Identifier, Long> RETRY_SCHEDULE = new ConcurrentHashMap<>();
    private static final Set<Identifier> RETRY_FAILED = ConcurrentHashMap.newKeySet();

    private static long currentGameTick() {
        var level = Minecraft.getInstance().level;
        return level != null ? level.getGameTime() : 0L;
    }

    public static Identifier normalizeForCache(Identifier texture) {
        //? if <1.21.2 {
        /*// Ice and Fire dragon texture keys carry trailing booleans that changed between builds
        if ("iceandfire".equals(texture.getNamespace()) && texture.getPath().startsWith("dragon_texture_")) {
            String stripped = stripTrailingBooleans(texture.getPath());
            if (stripped != texture.getPath()) {
                return Identifier.fromNamespaceAndPath(texture.getNamespace(), stripped);
            }
        }
        *///?}
        return texture;
    }

    //? if <1.21.2 {
    /*private static String stripTrailingBooleans(String path) {
        String s = path;
        while (s.endsWith("true") || s.endsWith("false")) {
            s = s.endsWith("true") ? s.substring(0, s.length() - 4) : s.substring(0, s.length() - 5);
        }
        return s;
    }
    *///?}

    public static boolean canRead(Identifier textureId) {
        Identifier cacheKey = normalizeForCache(textureId);
        if (CACHE.containsKey(cacheKey)) {
            return true;
        }

        if (RETRY_FAILED.contains(cacheKey)) {
            return false;
        }

        Long retryAt = RETRY_SCHEDULE.get(cacheKey);
        if (retryAt != null && currentGameTick() < retryAt) {
            return false;
        }

        if (existsInResources(textureId)) {
            return true;
        }

        //? if <1.21.2 {
        /*TextureManager tm = Minecraft.getInstance().getTextureManager();
        AbstractTexture tex = tm.getTexture(textureId, null);
        if (tex == null) {
            return false;
        }

        if (tex instanceof DynamicTexture dynamicTexture) {
            return dynamicTexture.getPixels() != null;
        }

        if (tex instanceof HttpTexture httpTexture) {
            return httpTexture.file != null && httpTexture.file.exists();
        }

        // Any other registered AbstractTexture (ArrayLayeredTextures from Ice and Fire for instance) can be read via GL readback
        if (RenderSystem.isOnRenderThreadOrInit()) {
            try {
                return tex.getId() >= 0;
            } catch (Exception ignored) {}
        }

        return false;
        *///?} else {
        String path = textureId.getPath();
        if (path.startsWith("skins/")) {
            String hash = path.substring("skins/".length());
            if (hash.length() > 2) {
                if (Files.isRegularFile(skinCacheFile(hash))) {
                    return true;
                }
            }
        }

        if (!textureId.getNamespace().equals("visualhealth")) {
            try {
                AbstractTexture tex = Minecraft.getInstance().getTextureManager().getTexture(textureId);
                if (tex instanceof DynamicTexture dynamicTexture && dynamicTexture.getPixels() != null) {
                    return true;
                }
            } catch (Exception ignored) {
            }
        }

        return false;
        //?}
    }

    public static NativeImage readTexture(Identifier textureId) {
        Identifier cacheKey = normalizeForCache(textureId);
        if (CACHE.containsKey(cacheKey)) {
            NativeImage cached = CACHE.get(cacheKey);
            if (cached != null) {
                return copyImage(cached);
            }
        }

        if (RETRY_FAILED.contains(cacheKey)) {
            return null;
        }

        Long retryAt = RETRY_SCHEDULE.get(cacheKey);
        if (retryAt != null && currentGameTick() < retryAt) {
            return null;
        }

        NativeImage image = loadTexture(textureId);
        if (image != null) {
            RETRY_SCHEDULE.remove(cacheKey);
            CACHE.put(cacheKey, copyImage(image));
            return image;
        }

        handleLoadFailure(textureId);
        return null;
    }

    private static void handleLoadFailure(Identifier textureId) {
        Identifier cacheKey = normalizeForCache(textureId);
        if (RETRY_SCHEDULE.containsKey(cacheKey)) {
            VisualHealth.LOGGER.warn("Could not load texture {}, giving up after retry", textureId);
            RETRY_SCHEDULE.remove(cacheKey);
            RETRY_FAILED.add(cacheKey);
        } else {
            VisualHealth.LOGGER.warn("Could not load texture {}, will retry in {} ticks", textureId, RETRY_DELAY_TICKS);
            RETRY_SCHEDULE.put(cacheKey, currentGameTick() + RETRY_DELAY_TICKS);
        }
    }

    private static boolean existsInResources(Identifier textureId) {
        try {
            ResourceManager rm = Minecraft.getInstance().getResourceManager();
            rm.open(textureId).close();
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    //? if >=1.21.2 {
    private static Path skinCacheFile(String hash) {
        return Minecraft.getInstance().gameDirectory.toPath()
                .resolve("skins")
                .resolve(hash.substring(0, 2))
                .resolve(hash);
    }
    //?}

    private static NativeImage loadTexture(Identifier textureId) {
        // Try resource pack first (works for mob textures, default skins)
        try {
            ResourceManager rm = Minecraft.getInstance().getResourceManager();
            try (var resource = rm.open(textureId)) {
                return NativeImage.read(resource);
            }
        } catch (Exception ignored) {
        }

        //? if <1.21.2 {
        /*// Get registered texture (returns null if not registered, avoids auto-creating SimpleTexture)
        TextureManager tm = Minecraft.getInstance().getTextureManager();
        AbstractTexture tex = tm.getTexture(textureId, null);

        if (tex == null) {
            return null;
        }

        // Try DynamicTexture (catch any other mods' runtime changes too)
        if (tex instanceof DynamicTexture dynamicTexture) {
            NativeImage pixels = dynamicTexture.getPixels();
            if (pixels != null) {
                VisualHealth.LOGGER.debug("Read texture from DynamicTexture: {} ({}x{})",
                        textureId, pixels.getWidth(), pixels.getHeight());
                return copyImage(pixels);
            }
        }

        // Try HttpTexture disk cache (player skins)
        if (tex instanceof HttpTexture httpTexture) {
            java.io.File cacheFile = httpTexture.file;
            if (cacheFile != null && cacheFile.exists()) {
                try (FileInputStream fis = new FileInputStream(cacheFile)) {
                    NativeImage image = NativeImage.read(fis);
                    VisualHealth.LOGGER.debug("Read player skin from disk cache: {} ({}x{})",
                            cacheFile.getName(), image.getWidth(), image.getHeight());
                    return image;
                } catch (Exception e) {
                    VisualHealth.LOGGER.error("Failed to read skin texture from disk cache for {}: {}",
                            textureId, e.getMessage());
                }
            }
        }

        // Fallback: GL texture readback for custom AbstractTextures like the ArrayLayeredTexture from Ice and Fire's dragons
        return readFromGLTexture(textureId, tex);
        *///?} else {
        try {
            AbstractTexture tex = Minecraft.getInstance().getTextureManager().getTexture(textureId);
            if (tex instanceof DynamicTexture dynamicTexture) {
                NativeImage pixels = dynamicTexture.getPixels();
                if (pixels != null) {
                    VisualHealth.LOGGER.debug("Read texture from DynamicTexture: {} ({}x{})",
                            textureId, pixels.getWidth(), pixels.getHeight());
                    return copyImage(pixels);
                }
            }
        } catch (Exception ignored) {
        }

        try {
            String path = textureId.getPath();
            if (path.startsWith("skins/")) {
                String hash = path.substring("skins/".length());
                if (hash.length() > 2) {
                    Path skinFile = skinCacheFile(hash);
                    if (Files.isRegularFile(skinFile)) {
                        try (InputStream is = Files.newInputStream(skinFile)) {
                            NativeImage image = NativeImage.read(is);
                            VisualHealth.LOGGER.debug("Read player skin from disk cache: {} ({}x{})",
                                    skinFile.getFileName(), image.getWidth(), image.getHeight());
                            return image;
                        }
                    }
                }
            }
        } catch (Exception e) {
            VisualHealth.LOGGER.error("Failed to read skin texture from disk cache for {}: {}",
                    textureId, e.getMessage());
        }

        return null;
        //?}
    }

    //? if <1.21.2 {
    /*private static NativeImage readFromGLTexture(Identifier textureId, AbstractTexture tex) {
        if (!RenderSystem.isOnRenderThreadOrInit()) {
            return null;
        }

        int glId;
        try {
            glId = tex.getId();
        } catch (Exception e) {
            return null;
        }
        if (glId < 0) {
            return null;
        }

        int prevBinding = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, glId);

        try {
            int width = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH);
            int height = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT);

            if (width <= 0 || height <= 0) {
                VisualHealth.LOGGER.debug("GL readback: invalid dimensions {}x{} for {}", width, height, textureId);
                return null;
            }

            NativeImage image = new NativeImage(width, height, true);
            image.downloadTexture(0, false);

            VisualHealth.LOGGER.info("Read texture from GL readback: {} ({}x{})", textureId, width, height);
            return image;
        } catch (Exception e) {
            VisualHealth.LOGGER.debug("GL readback failed for {}: {}", textureId, e.getMessage());
            return null;
        } finally {
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, prevBinding);
        }
    }
    *///?}

    private static NativeImage copyImage(NativeImage source) {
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

    //? if <1.21.2 {
    /*@Nullable
    public static AnimationInfo getAnimationInfo(Identifier textureId, int imageWidth, int imageHeight) {
        try {
            ResourceManager rm = Minecraft.getInstance().getResourceManager();
            Optional<Resource> resourceOpt = rm.getResource(textureId);
            if (resourceOpt.isEmpty()) return null;

            Resource resource = resourceOpt.get();
            AnimationMetadataSection animMeta = resource.metadata()
                    .getSection(AnimationMetadataSection.SERIALIZER)
                    .orElse(AnimationMetadataSection.EMPTY);

            if (animMeta == AnimationMetadataSection.EMPTY) return null;

            var frameSize = animMeta.calculateFrameSize(imageWidth, imageHeight);
            int fw = frameSize.width();
            int fh = frameSize.height();
            if (fh <= 0 || imageHeight % fh != 0 || fh == imageHeight) return null;

            int frameCount = imageHeight / fh;
            int defaultFrameTime = animMeta.getDefaultFrameTime();
            return new AnimationInfo(fw, fh, frameCount, defaultFrameTime);
        } catch (Exception ignored) {
        }
        return null;
    }

    public record AnimationInfo(int frameWidth, int frameHeight, int frameCount, int defaultFrameTime) {}
    *///?}

    public static void clearCache() {
        int cacheSize = CACHE.size();
        for (NativeImage image : CACHE.values()) {
            try { image.close(); } catch (Exception ignored) {}
        }
        CACHE.clear();

        int failedSize = RETRY_FAILED.size();
        RETRY_SCHEDULE.clear();
        RETRY_FAILED.clear();

        if (cacheSize > 0 || failedSize > 0) {
            VisualHealth.LOGGER.info("Cleared {} skin texture cache entries, {} retry failed textures",
                    cacheSize, failedSize);
        }
    }
}
