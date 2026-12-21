package win.demistorm.visual_health.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import win.demistorm.visual_health.VisualHealth;

public class DamageOverlayLayer<T extends LivingEntity, M extends EntityModel<T>>
        extends RenderLayer<T, M> {

    public DamageOverlayLayer(RenderLayerParent<T, M> renderer) {
        super(renderer);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight,
                       T entity, float limbSwing, float limbSwingAmount, float partialTick,
                       float ageInTicks, float netHeadYaw, float headPitch) {

        DamageOverlayRouter.Route route = DamageOverlayRouter.route(entity);
        if (route == null) {
            return;
        }

        M model = getParentModel();

        if (route.emissive()) {
            renderEmissiveOverlay(poseStack, bufferSource, model, route);
        } else {
            renderFallbackOverlay(poseStack, bufferSource, model, packedLight, route);
        }
    }

    private void renderEmissiveOverlay(PoseStack poseStack, MultiBufferSource bufferSource,
                                        M model, DamageOverlayRouter.Route route) {
        try {
            ResourceLocation woundTexture = route.woundTexture();

            int overlay = net.minecraft.client.renderer.entity.LivingEntityRenderer.getOverlayCoords(route.entity(), 0.0f);

            poseStack.pushPose();

            RenderType renderType = RenderType.entityTranslucentEmissive(woundTexture);
            int finalPackedLight = LightTexture.FULL_BRIGHT;

            VertexConsumer vertexConsumer = bufferSource.getBuffer(renderType);
            model.renderToBuffer(poseStack, vertexConsumer, finalPackedLight, overlay);

            poseStack.popPose();

            VisualHealth.LOGGER.debug("Rendered emissive weapon-only damage overlay for {} (ID: {}) at tier {}",
                    route.entity().getName().getString(), route.entity().getId(), route.damageTier());

        } catch (Exception e) {
            VisualHealth.LOGGER.error("Failed to render emissive overlay for {}: {}",
                    route.entity().getName().getString(), e.getMessage());
        }
    }

    private void renderFallbackOverlay(PoseStack poseStack, MultiBufferSource bufferSource,
                                        M model, int packedLight, DamageOverlayRouter.Route route) {
        try {
            ResourceLocation woundTexture = route.woundTexture();

            int overlay = net.minecraft.client.renderer.entity.LivingEntityRenderer.getOverlayCoords(route.entity(), 0.0f);

            poseStack.pushPose();

            RenderType renderType = RenderType.entityTranslucent(woundTexture);

            VertexConsumer vertexConsumer = bufferSource.getBuffer(renderType);
            model.renderToBuffer(poseStack, vertexConsumer, packedLight, overlay);

            poseStack.popPose();

            VisualHealth.LOGGER.debug("Rendered fallback damage overlay for {} (ID: {}) at tier {}",
                    route.entity().getName().getString(), route.entity().getId(), route.damageTier());

        } catch (Exception e) {
            VisualHealth.LOGGER.error("Failed to render fallback overlay for {}: {}",
                    route.entity().getName().getString(), e.getMessage());
        }
    }
}
