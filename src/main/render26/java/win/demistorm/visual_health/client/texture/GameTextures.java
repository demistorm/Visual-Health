package win.demistorm.visual_health.client.texture;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.resources.Identifier;

public final class GameTextures {

    private GameTextures() {
    }

    // Reads the frame that is currently bound (no animated composite needed)
    public static Identifier registerAnimated(Identifier texture, String cacheKey, String dynamicPath,
                                              NativeImage baseImage, WoundStamp stamp) {
        return null;
    }
}
