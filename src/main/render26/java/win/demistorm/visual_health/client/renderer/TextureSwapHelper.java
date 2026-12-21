package win.demistorm.visual_health.client.renderer;

import com.mojang.blaze3d.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import win.demistorm.visual_health.VisualHealth;
import win.demistorm.visual_health.client.compat.EtfEmissiveCompat;
import win.demistorm.visual_health.client.damagestate.EntityHealthTracker;
import win.demistorm.visual_health.client.texture.TextureLocator;

public final class TextureSwapHelper {

    private TextureSwapHelper() {}

    public static Identifier swapTexture(Identifier originalTexture, LivingEntity entity) {
        Identifier composited = CompositeTexture.create(entity, originalTexture);
        if (composited == null) return null;

        EtfEmissiveCompat.linkComposite(originalTexture, composited);
        return composited;
    }

    // Physics Mod renders through a texture view insteadf of rendertype
    public static GpuTextureView getCompositedTextureView(LivingEntity entity) {
        Identifier composited = compositeForTier(entity);
        if (composited == null) return null;

        try {
            return Minecraft.getInstance().getTextureManager()
                    .getTexture(composited).getTextureView();
        } catch (Exception e) {
            VisualHealth.LOGGER.debug("Failed to get texture view for composited texture: {}", e.getMessage());
        }
        return null;
    }

    private static Identifier compositeForTier(LivingEntity entity) {
        int tier = EntityHealthTracker.getDamageTier(entity.getId());
        if (tier <= 0) return null;

        Identifier baseTexture = TextureLocator.getEntityTexture(entity);
        if (baseTexture == null) return null;

        return CompositeTexture.generate(entity, baseTexture, tier);
    }
}
