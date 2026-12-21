package win.demistorm.visual_health.client.renderer;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import win.demistorm.visual_health.ConfigHelper;
import win.demistorm.visual_health.VisualHealth;
import win.demistorm.visual_health.client.DamageRenderCheck;
import win.demistorm.visual_health.client.damagestate.EntityHealthTracker;
import win.demistorm.visual_health.client.texture.TextureFilter;
import win.demistorm.visual_health.client.texture.WoundTextureGenerator;

// Decides whether a texture will be composited and does it
public final class CompositeTexture {

    private CompositeTexture() {
    }

    // Null when the texture gets no wounds or the composite failed
    public static Identifier create(LivingEntity entity, Identifier texture) {
        if (!DamageRenderCheck.shouldRender(entity, DamageRenderCheck.ALL)) return null;

        int damageTier = EntityHealthTracker.getDamageTier(entity.getId());
        if (damageTier == 0) return null;

        if (TextureFilter.shouldSkipTexture(texture)) return null;

        if (!ConfigHelper.INSTANCE.drawOnOptifineEmissives && texture.getPath().endsWith("_e.png")) return null;

        if (!DamageRenderCheck.isWithinRenderDistance(entity)) return null;

        Identifier composited = generate(entity, texture, damageTier);
        if (composited != null) {
            VisualHealth.LOGGER.debug("Swapped texture {} -> {} for {} (ID: {})",
                    texture, composited, entity.getName().getString(), entity.getId());
        }
        return composited;
    }

    // Sends the texture to be generated
    public static Identifier generate(LivingEntity entity, Identifier texture, int damageTier) {
        try {
            return WoundTextureGenerator.builder()
                    .category("composite")
                    .entity(entity)
                    .damageTier(damageTier)
                    .texture(texture)
                    .composite()
                    .generate();
        } catch (Exception e) {
            VisualHealth.LOGGER.error("Failed to swap texture for {}: {}",
                    entity.getName().getString(), e.getMessage(), e);
            return null;
        }
    }
}
