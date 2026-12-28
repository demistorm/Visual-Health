package win.demistorm.visual_health.client.texture;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import win.demistorm.visual_health.VisualHealth;

public final class GameTextures {

    private GameTextures() {
    }

    // Register image (DynamicTexture closes it with the texture)
    public static void register(ResourceLocation dynamicTextureId, NativeImage canvas) {
        DynamicTexture texture = new DynamicTexture(dynamicTextureId::toString, canvas);
        Minecraft.getInstance().getTextureManager().register(dynamicTextureId, texture);
    }

    public static void release(ResourceLocation dynamicTextureId) {
        Minecraft.getInstance().getTextureManager().release(dynamicTextureId);
    }

    // Pixels of a texture another mod uploaded at runtime (null when the game saved none)
    @Nullable
    public static NativeImage getPixels(ResourceLocation textureId) {
        if (Minecraft.getInstance().getTextureManager().getTexture(textureId, null) instanceof DynamicTexture dynamicTexture) {
            return dynamicTexture.getPixels();
        }
        return null;
    }

    // DynamicTexture holds pixels
    public static void forgetPixels() {
    }

    // Animated textures handling
    public static ResourceLocation registerAnimated(ResourceLocation texture, String cacheKey, String dynamicPath,
                                                    NativeImage baseImage, WoundStamp stamp) {
        SkinTextureReader.AnimationInfo animInfo = SkinTextureReader.getAnimationInfo(texture,
                baseImage.getWidth(), baseImage.getHeight());
        if (animInfo == null) return null;

        int fw = animInfo.frameWidth();
        int fh = animInfo.frameHeight();
        int frameCount = animInfo.frameCount();
        int fullW = baseImage.getWidth();
        int fullH = baseImage.getHeight();

        // Generate alpha mask and cell grid from frame 0 only
        boolean[][] alphaMask = new boolean[fw][fh];
        for (int x = 0; x < fw; x++) {
            for (int y = 0; y < fh; y++) {
                int pixel = baseImage.getPixelRGBA(x, y);
                alphaMask[x][y] = ((pixel >> 24) & 0xFF) == 255;
            }
        }
        int gridCols = fw / 8;
        int gridRows = fh / 8;
        boolean[] cellGrid = new boolean[gridRows * gridCols];
        for (int cellRow = 0; cellRow < gridRows; cellRow++) {
            for (int cellCol = 0; cellCol < gridCols; cellCol++) {
                int cx = cellCol * 8;
                int cy = cellRow * 8;
                boolean opaque = false;
                for (int dy = 0; dy < 8 && !opaque; dy++) {
                    for (int dx = 0; dx < 8 && !opaque; dx++) {
                        int px = cx + dx;
                        int py = cy + dy;
                        if (px < fw && py < fh && alphaMask[px][py]) {
                            opaque = true;
                        }
                    }
                }
                cellGrid[cellRow * gridCols + cellCol] = opaque;
            }
        }

        // Stamp wounds onto a transparent overlay at frame dimensions
        NativeImage woundOverlay = new NativeImage(fw, fh, true);
        stamp.stamp(woundOverlay, fw, fh, cellGrid);

        // Build the full sprite sheet with wounds applied to each frame
        NativeImage canvas = new NativeImage(fullW, fullH, true);
        for (int f = 0; f < frameCount; f++) {
            int frameY = f * fh;

            // copy original frame pixels
            for (int y = 0; y < fh; y++) {
                for (int x = 0; x < fw; x++) {
                    canvas.setPixelRGBA(x, frameY + y, baseImage.getPixelRGBA(x, frameY + y));
                }
            }

            // Blend wound overlay onto this frame
            for (int y = 0; y < fh; y++) {
                for (int x = 0; x < fw; x++) {
                    int overlayPixel = woundOverlay.getPixelRGBA(x, y);
                    int overlayAlpha = (overlayPixel >> 24) & 0xFF;
                    if (overlayAlpha == 0) continue;

                    int canvasPixel = canvas.getPixelRGBA(x, frameY + y);
                    float ratio = overlayAlpha / 255.0f;

                    int r = Math.min(255, (int) (((canvasPixel & 0xFF) * (1 - ratio)) + ((overlayPixel & 0xFF) * ratio)));
                    int g = Math.min(255, (int) ((((canvasPixel >> 8) & 0xFF) * (1 - ratio)) + (((overlayPixel >> 8) & 0xFF) * ratio)));
                    int b = Math.min(255, (int) ((((canvasPixel >> 16) & 0xFF) * (1 - ratio)) + (((overlayPixel >> 16) & 0xFF) * ratio)));
                    int a = Math.min(255, ((canvasPixel >> 24) & 0xFF) + overlayAlpha);

                    canvas.setPixelRGBA(x, frameY + y, (a << 24) | (b << 16) | (g << 8) | r);
                }
            }

            // Apply alpha mask for this frame
            for (int y = 0; y < fh; y++) {
                for (int x = 0; x < fw; x++) {
                    if (!alphaMask[x][y]) {
                        int canvasY = frameY + y;
                        int basePixel = baseImage.getPixelRGBA(x, canvasY);
                        int baseAlpha = (basePixel >> 24) & 0xFF;
                        if (baseAlpha > 0) {
                            canvas.setPixelRGBA(x, canvasY, basePixel);
                        } else {
                            canvas.setPixelRGBA(x, canvasY, 0x00000000);
                        }
                    }
                }
            }
        }

        woundOverlay.close();

        VisualHealth.LOGGER.debug("Animated composite: {} frames of {}x{} for texture {}",
                frameCount, fw, fh, texture);
        var textureManager = Minecraft.getInstance().getTextureManager();
        ResourceLocation dynamicTextureId = ResourceLocation.fromNamespaceAndPath("visualhealth", dynamicPath);

        AnimatedDynamicTexture animTexture = new AnimatedDynamicTexture(
                canvas, fw, fh, animInfo.defaultFrameTime());
        textureManager.register(dynamicTextureId, animTexture);

        WoundTextureGenerator.cacheResult(cacheKey, dynamicTextureId, canvas);

        return dynamicTextureId;
    }
}
