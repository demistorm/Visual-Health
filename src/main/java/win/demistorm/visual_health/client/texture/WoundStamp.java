package win.demistorm.visual_health.client.texture;

import com.mojang.blaze3d.platform.NativeImage;

// Stamps wounds onto a canvas (see GameTextures.registerAnimated)
@FunctionalInterface
public interface WoundStamp {
    void stamp(NativeImage canvas, int width, int height, boolean[] cellGrid);
}
