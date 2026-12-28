package win.demistorm.visual_health.client.texture;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
//? if <26.4 {
import net.minecraft.client.renderer.texture.DynamicTexture;
//?}
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;
//? if >=26.4 {
/*import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.client.renderer.texture.TextureResources;
import win.demistorm.visual_health.VisualHealth;

import java.util.Comparator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
*///?}

public final class GameTextures {

    private GameTextures() {
    }

    //? if >=26.4 {
    /*private record Uploaded(TextureResources texture, NativeImage image) {
        void close() {
            texture.close();
            image.close();
        }
    }

    private record KeptCopy(NativeImage image, int pixels, int order) {}

    // Copies of runtime uploads (closed ones removed first then the oldest)
    private static final Map<GpuTextureView, KeptCopy> KEPT_COPIES = new ConcurrentHashMap<>();
    private static final Map<Identifier, Uploaded> UPLOADED = new ConcurrentHashMap<>();
    private static final AtomicInteger KEPT_ORDER = new AtomicInteger();
    private static final AtomicInteger KEPT_PIXELS = new AtomicInteger();
    private static final int MAX_KEPT_PIXELS = 1024 * 1024;
    private static final int MAX_KEPT_PIXELS_TOTAL = 16 * 1024 * 1024;

    // True when the view of the copy is closed
    private static boolean dropIfClosed(Map.Entry<GpuTextureView, KeptCopy> entry) {
        if (!entry.getKey().isClosed()) return false;
        KEPT_PIXELS.addAndGet(-entry.getValue().pixels());
        entry.getValue().image().close();
        return true;
    }

    private static void evictCopies() {
        if (KEPT_PIXELS.get() > MAX_KEPT_PIXELS_TOTAL) {
            KEPT_COPIES.entrySet().removeIf(GameTextures::dropIfClosed);
        }
        while (KEPT_PIXELS.get() > MAX_KEPT_PIXELS_TOTAL) {
            Map.Entry<GpuTextureView, KeptCopy> oldest = KEPT_COPIES.entrySet().stream()
                    .min(Comparator.comparingInt(entry -> entry.getValue().order())).orElse(null);
            if (oldest == null || !KEPT_COPIES.remove(oldest.getKey(), oldest.getValue())) return;
            KEPT_PIXELS.addAndGet(-oldest.getValue().pixels());
            oldest.getValue().image().close();
        }
    }
    *///?}

    // Reads the frame that is currently bound (no animated composite needed)
    public static Identifier registerAnimated(Identifier texture, String cacheKey, String dynamicPath,
                                               NativeImage baseImage, WoundStamp stamp) {
        return null;
    }

    public static void register(Identifier dynamicTextureId, NativeImage canvas) {
        //? if <26.4 {
        DynamicTexture texture = new DynamicTexture(dynamicTextureId::toString, canvas);
        Minecraft.getInstance().getTextureManager().register(dynamicTextureId, texture);
        //?} else {
        /*Uploaded uploaded = new Uploaded(TextureResources.from2dImage(dynamicTextureId::toString, canvas), canvas);
        Uploaded old = UPLOADED.put(dynamicTextureId, uploaded);
        if (old != null) old.close();
        Minecraft.getInstance().getTextureManager().registerProvider(dynamicTextureId, new ExternalTextureProvider(uploaded.texture()));
        *///?}
    }

    // Manager release leaves the GPU handle alone (26.4+)
    public static void release(Identifier dynamicTextureId) {
        //? if <26.4 {
        Minecraft.getInstance().getTextureManager().release(dynamicTextureId);
        //?} else {
        /*Uploaded uploaded = UPLOADED.remove(dynamicTextureId);
        Minecraft.getInstance().getTextureManager().release(dynamicTextureId);
        if (uploaded != null) uploaded.close();
        *///?}
    }

    // Pixels of a texture another mod uploaded at runtime (null when the game saved none)
    @Nullable
    public static NativeImage getPixels(Identifier textureId) {
        //? if <26.4 {
        if (Minecraft.getInstance().getTextureManager().getTexture(textureId) instanceof DynamicTexture dynamicTexture) {
            return dynamicTexture.getPixels();
        }
        return null;
        //?} else {
        /*if (KEPT_COPIES.isEmpty()) return null;
        TextureHandle handle = Minecraft.getInstance().getTextureManager().getTexture(textureId);
        KeptCopy kept = KEPT_COPIES.get(handle.textureView());
        return kept != null ? kept.image() : null;
        *///?}
    }

    // Drops the kept copies of closed uploads (resource reload)
    public static void forgetPixels() {
        //? if >=26.4 {
        /*int before = KEPT_COPIES.size();
        KEPT_COPIES.entrySet().removeIf(GameTextures::dropIfClosed);
        VisualHealth.LOGGER.debug("Dropped {} closed runtime copies on reload, {} kept", before - KEPT_COPIES.size(), KEPT_COPIES.size());
        *///?}
    }

    // Hook of TextureResources.from2dImage (runtime uploads of other mods keep a CPU copy)
    public static void keepCopy(String label, NativeImage image, Object resources) {
        //? if >=26.4 {
        /*try {
            Identifier id = Identifier.tryParse(label);
            if (id == null || "visualhealth".equals(id.getNamespace())) return;
            if (Minecraft.getInstance().getResourceManager().getResource(id).isPresent()) return;
            int pixels = image.getWidth() * image.getHeight();
            if (pixels > MAX_KEPT_PIXELS) return;

            NativeImage copy = new NativeImage(image.getWidth(), image.getHeight(), false);
            copy.copyFrom(image);
            GpuTextureView view = ((TextureHandle) resources).textureView();
            KeptCopy previous = KEPT_COPIES.put(view, new KeptCopy(copy, pixels, KEPT_ORDER.incrementAndGet()));
            if (previous != null) {
                KEPT_PIXELS.addAndGet(-previous.pixels());
                previous.image().close();
            }
            KEPT_PIXELS.addAndGet(pixels);
            VisualHealth.LOGGER.debug("Kept a CPU copy of runtime texture {} ({}x{})", id, image.getWidth(), image.getHeight());
            evictCopies();
        } catch (Exception e) {
            VisualHealth.LOGGER.debug("Failed to keep a copy of runtime texture {}: {}", label, e.getMessage());
        }
        *///?}
    }
}
