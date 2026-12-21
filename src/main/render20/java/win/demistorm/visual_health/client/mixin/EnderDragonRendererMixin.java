package win.demistorm.visual_health.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EnderDragonRenderer;
import net.minecraft.client.renderer.entity.EnderDragonRenderer.DragonModel;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import win.demistorm.visual_health.VisualHealth;
import win.demistorm.visual_health.client.renderer.DamageOverlayRouter;

@Mixin(EnderDragonRenderer.class)
public abstract class EnderDragonRendererMixin {

    @Final
    @Shadow
    private DragonModel model;

    @Inject(
            method = "render(Lnet/minecraft/world/entity/boss/enderdragon/EnderDragon;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/vertex/PoseStack;popPose()V",
                    ordinal = 1
            )
    )
    private void visualhealth$renderWounds(EnderDragon dragon, float entityYaw, float partialTick,
                                            PoseStack poseStack, MultiBufferSource bufferSource,
                                            int packedLight, CallbackInfo ci) {
        DamageOverlayRouter.Route route = DamageOverlayRouter.routeDragon(dragon, dragon.dragonDeathTime > 0);
        if (route == null) return;

        int entityId = route.entity().getId();
        int damageTier = route.damageTier();

        try {
            ResourceLocation woundTexture = route.woundTexture();

            RenderType renderType = RenderType.entityTranslucentEmissive(woundTexture);
            VertexConsumer vertexConsumer = bufferSource.getBuffer(renderType);
            this.model.renderToBuffer(poseStack, vertexConsumer,
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);

            VisualHealth.LOGGER.debug("Rendered emissive dragon wounds (ID: {}) at tier {}",
                    entityId, damageTier);
        } catch (Exception e) {
            VisualHealth.LOGGER.error("Failed to render dragon wounds: {}", e.getMessage());
        }
    }
}
