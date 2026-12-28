package win.demistorm.visual_health.client.renderer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import win.demistorm.visual_health.VisualHealth;
import win.demistorm.visual_health.client.DamageRenderCheck;
import win.demistorm.visual_health.client.compat.CorpseCompat;
import win.demistorm.visual_health.client.compat.RagdollCompat;
import win.demistorm.visual_health.client.damagestate.EntityHealthTracker;
import win.demistorm.visual_health.client.texture.TextureLocator;

public final class BufferSourceSwapHelper {

    private BufferSourceSwapHelper() {}

    public static RenderType swapTexture(RenderType renderType) {
        RenderType corpseResult = handleCorpseTexture(renderType);
        if (corpseResult != null) return corpseResult;

        RenderType ragdollResult = handleRagdollTexture(renderType);
        if (ragdollResult != null) return ragdollResult;

        LivingEntity entity = EntityHealthTracker.getCurrentRenderEntity();
        if (entity == null) return renderType;

        if (RenderTypeHelper.shouldSkipRenderType(renderType)) {
            VisualHealth.LOGGER.debug("VH swap: skipped render type {}", renderType);
            return renderType;
        }

        ResourceLocation texture = RenderTypeHelper.extractTexture(renderType);
        if (texture == null) {
            VisualHealth.LOGGER.debug("VH swap: extractTexture returned null for rt={}", renderType);
            return renderType;
        }

        ResourceLocation replacement = CompositeTexture.create(entity, texture);
        if (replacement == null) return renderType;

        return RenderTypeHelper.createWithTexture(renderType, texture, replacement);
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

    private static RenderType handleRagdollTexture(RenderType renderType) {
        if (!RagdollCompat.isActive()) return null;
        if (RenderTypeHelper.shouldSkipRenderType(renderType)) return null;

        ResourceLocation texture = RenderTypeHelper.extractTexture(renderType);
        if (texture == null) return null;

        ResourceLocation replacement = RagdollCompat.swapTexture(texture);
        if (replacement == null) return null;

        return RenderTypeHelper.createWithTexture(renderType, texture, replacement);
    }

    // Physics Mod renders through a GL texture id
    public static Integer getCompositedTextureGLId(LivingEntity entity) {
        int tier = EntityHealthTracker.getDamageTier(entity.getId());
        if (tier <= 0) return null;

        ResourceLocation baseTexture = TextureLocator.getEntityTexture(entity);
        if (baseTexture == null) return null;

        ResourceLocation composited = CompositeTexture.generate(entity, baseTexture, tier);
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
