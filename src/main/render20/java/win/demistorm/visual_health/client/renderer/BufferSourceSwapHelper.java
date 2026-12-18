package win.demistorm.visual_health.client.renderer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import win.demistorm.visual_health.ConfigHelper;
import win.demistorm.visual_health.VisualHealth;
import win.demistorm.visual_health.client.DamageRenderCheck;
import win.demistorm.visual_health.client.compat.CorpseCompat;
import win.demistorm.visual_health.client.damagestate.EntityHealthTracker;
import win.demistorm.visual_health.client.texture.TextureFilter;
import win.demistorm.visual_health.client.texture.TextureLocator;
import win.demistorm.visual_health.client.texture.WoundTextureGenerator;

public final class BufferSourceSwapHelper {

    private static final int RENDER_DISTANCE_SQ = 96 * 96;

    private BufferSourceSwapHelper() {}

    public static RenderType swapTexture(RenderType renderType) {
        RenderType corpseResult = handleCorpseTexture(renderType);
        if (corpseResult != null) return corpseResult;

        LivingEntity entity = EntityHealthTracker.getCurrentRenderEntity();
        if (entity == null) {
            // if (debugLogCounter < 5) VisualHealth.LOGGER.debug("VH swap: entity is null");
            return renderType;
        }

        if (!DamageRenderCheck.shouldRender(entity, DamageRenderCheck.ALL)) {
            return renderType;
        }

        int damageTier = EntityHealthTracker.getDamageTier(entity.getId());
        if (damageTier == 0) return renderType;

        if (RenderTypeHelper.shouldSkipRenderType(renderType)) {
            VisualHealth.LOGGER.debug("VH swap: {} tier={} skipped render type {}",
                    entity.getName().getString(), damageTier, renderType);
            return renderType;
        }

        ResourceLocation texture = RenderTypeHelper.extractTexture(renderType);
        if (texture == null) {
            VisualHealth.LOGGER.debug("VH swap: {} tier={} but extractTexture returned null for rt={}",
                    entity.getName().getString(), damageTier, renderType);
            return renderType;
        }

        if (TextureFilter.shouldSkipTexture(texture)) {
            VisualHealth.LOGGER.debug("VH swap: {} tier={} texture {} filtered by path",
                    entity.getName().getString(), damageTier, texture);
            return renderType;
        }

        if (!ConfigHelper.INSTANCE.drawOnOptifineEmissives && texture.getPath().endsWith("_e.png")) {
            return renderType;
        }

        if (entity.distanceToSqr(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition())
                > RENDER_DISTANCE_SQ) {
            VisualHealth.LOGGER.debug("VH swap: {} too far away", entity.getName().getString());
            return renderType;
        }

        VisualHealth.LOGGER.debug("VH swap: attempting composite for {} tier={} texture={}",
                entity.getName().getString(), damageTier, texture);

        try {
            ResourceLocation replacement = WoundTextureGenerator.builder()
                    .category("composite")
                    .entity(entity)
                    .damageTier(damageTier)
                    .texture(texture)
                    .composite()
                    .generate();

            if (replacement != null) {
                RenderType swapped = RenderTypeHelper.createWithTexture(renderType, texture, replacement);
                VisualHealth.LOGGER.debug("Swapped texture {} -> {} for {} (ID: {})",
                        texture, replacement, entity.getName().getString(), entity.getId());
                return swapped;
            } else {
                VisualHealth.LOGGER.debug("VH swap: generateCompositedTexture returned null for {}",
                        entity.getName().getString());
            }
        } catch (Exception e) {
            VisualHealth.LOGGER.error("Failed to swap texture for {}: {}",
                    entity.getName().getString(), e.getMessage(), e);
        }

        return renderType;
    }

    // Corpse bodies use a cloned render type for the wounded skin
    private static RenderType handleCorpseTexture(RenderType renderType) {
        if (!CorpseCompat.isCorpseActive()) return null;
        if (!DamageRenderCheck.shouldRenderCorpseDamage()) return null;

        if (RenderTypeHelper.shouldSkipRenderType(renderType)) return null;

        ResourceLocation texture = RenderTypeHelper.extractTexture(renderType);
        if (texture == null) return null;

        ResourceLocation replacement = CorpseCompat.swapCorpseTexture(texture);
        if (replacement == null) return null;

        return RenderTypeHelper.createWithTexture(renderType, texture, replacement);
    }

    // Physics Mod renders through a GL texture id
    public static Integer getCompositedTextureGLId(LivingEntity entity) {
        int tier = EntityHealthTracker.getDamageTier(entity.getId());
        if (tier <= 0) return null;

        ResourceLocation baseTexture = TextureLocator.getEntityTexture(entity);
        if (baseTexture == null) return null;

        ResourceLocation composited = WoundTextureGenerator.builder()
                .category("composite")
                .entity(entity)
                .damageTier(tier)
                .texture(baseTexture)
                .composite()
                .generate();
        if (composited == null) return null;

        try {
            AbstractTexture tex = Minecraft.getInstance().getTextureManager().getTexture(composited);
            return tex.getId();
        } catch (Exception e) {
            VisualHealth.LOGGER.debug("Failed to get GL ID for composited texture: {}", e.getMessage());
        }
        return null;
    }
}
