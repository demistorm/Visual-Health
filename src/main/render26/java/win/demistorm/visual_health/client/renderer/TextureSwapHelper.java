package win.demistorm.visual_health.client.renderer;

import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.textures.GpuTextureView;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import win.demistorm.visual_health.ConfigHelper;
import win.demistorm.visual_health.VisualHealth;
import win.demistorm.visual_health.client.DamageRenderCheck;
import win.demistorm.visual_health.client.compat.EtfEmissiveCompat;
import win.demistorm.visual_health.client.damagestate.EntityHealthTracker;
import win.demistorm.visual_health.client.texture.TextureFilter;
import win.demistorm.visual_health.client.texture.TextureLocator;
import win.demistorm.visual_health.client.texture.WoundTextureGenerator;

public final class TextureSwapHelper {

    private static final int RENDER_DISTANCE_SQ = 96 * 96;

    private TextureSwapHelper() {}

    public static Identifier swapTexture(Identifier originalTexture, LivingEntity entity) {
        if (!DamageRenderCheck.shouldRender(entity, DamageRenderCheck.ALL)) {
            return null;
        }

        int damageTier = EntityHealthTracker.getDamageTier(entity.getId());
        if (damageTier == 0) return null;

        if (TextureFilter.shouldSkipTexture(originalTexture)) return null;

        if (!ConfigHelper.INSTANCE.drawOnOptifineEmissives && originalTexture.getPath().endsWith("_e.png")) {
            return null;
        }

        if (entity.distanceToSqr(Minecraft.getInstance().gameRenderer.getMainCamera().position())
                > RENDER_DISTANCE_SQ) {
            return null;
        }

        try {
            Identifier composited = WoundTextureGenerator.builder()
                    .category("composite")
                    .entity(entity)
                    .damageTier(damageTier)
                    .texture(originalTexture)
                    .composite()
                    .generate();

            if (composited != null) {
                EtfEmissiveCompat.linkComposite(originalTexture, composited);
                VisualHealth.LOGGER.debug("Swapped texture {} -> {} for {} (ID: {})",
                        originalTexture, composited, entity.getName().getString(), entity.getId());
                return composited;
            }
        } catch (Exception e) {
            VisualHealth.LOGGER.error("Failed to swap texture for {}: {}",
                    entity.getName().getString(), e.getMessage(), e);
        }

        return null;
    }

    // Physics Mod renders through a texture view insteadf of rendertype
    public static GpuTextureView getCompositedTextureView(LivingEntity entity) {
        int tier = EntityHealthTracker.getDamageTier(entity.getId());
        if (tier <= 0) return null;

        Identifier baseTexture = TextureLocator.getEntityTexture(entity);
        if (baseTexture == null) return null;

        Identifier composited = WoundTextureGenerator.builder()
                .category("composite")
                .entity(entity)
                .damageTier(tier)
                .texture(baseTexture)
                .composite()
                .generate();
        if (composited == null) return null;

        try {
            return Minecraft.getInstance().getTextureManager()
                    .getTexture(composited).getTextureView();
        } catch (Exception e) {
            VisualHealth.LOGGER.debug("Failed to get texture view for composited texture: {}", e.getMessage());
        }
        return null;
    }
}
