package win.demistorm.visual_health.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import win.demistorm.visual_health.VisualHealth;
import win.demistorm.visual_health.client.damagestate.EntityHealthTracker;

public class DamageOverlayLayer<S extends LivingEntityRenderState, M extends EntityModel<? super S>>
        extends RenderLayer<S, M> {

    public DamageOverlayLayer(RenderLayerParent<S, M> renderer) {
        super(renderer);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int packedLight,
                       S entityRenderState, float limbSwing, float limbSwingAmount) {

        net.minecraft.world.entity.LivingEntity entity = EntityHealthTracker.getCurrentRenderEntity();
        if (entity == null) return;

        DamageOverlayRouter.Route route = DamageOverlayRouter.route(entity);
        if (route == null) return;

        M model = getParentModel();

        if (route.emissive()) {
            renderEmissiveOverlay(poseStack, submitNodeCollector, entityRenderState, model, route);
        } else {
            renderFallbackOverlay(poseStack, submitNodeCollector, packedLight, entityRenderState, model, route);
        }
    }

    private void renderEmissiveOverlay(PoseStack poseStack, SubmitNodeCollector submitNodeCollector,
                                        S entityRenderState, M model, DamageOverlayRouter.Route route) {
        try {
            Identifier woundTexture = route.woundTexture();

            int overlay = net.minecraft.client.renderer.entity.LivingEntityRenderer
                    .getOverlayCoords(entityRenderState, 0.0f);

            RenderType renderType = RenderTypes.entityTranslucentEmissive(woundTexture);
            int finalPackedLight = LightTexture.FULL_BRIGHT;

            poseStack.pushPose();

            submitNodeCollector.order(0).submitModel(model, entityRenderState, poseStack, renderType,
                    finalPackedLight, overlay, -1, null, 0, null);

            poseStack.popPose();

            VisualHealth.LOGGER.debug("Rendered emissive weapon-only damage overlay for {} (ID: {}) at tier {}",
                    route.entity().getName().getString(), route.entity().getId(), route.damageTier());

        } catch (Exception e) {
            VisualHealth.LOGGER.error("Failed to render emissive overlay for {}: {}",
                    route.entity().getName().getString(), e.getMessage());
        }
    }

    private void renderFallbackOverlay(PoseStack poseStack, SubmitNodeCollector submitNodeCollector,
                                        int packedLight, S entityRenderState, M model,
                                        DamageOverlayRouter.Route route) {
        try {
            Identifier woundTexture = route.woundTexture();

            int overlay = net.minecraft.client.renderer.entity.LivingEntityRenderer
                    .getOverlayCoords(entityRenderState, 0.0f);

            poseStack.pushPose();

            RenderType renderType = RenderTypes.entityTranslucent(woundTexture);

            submitNodeCollector.order(0).submitModel(model, entityRenderState, poseStack, renderType,
                    packedLight, overlay, -1, null, 0, null);

            poseStack.popPose();

            VisualHealth.LOGGER.debug("Rendered fallback damage overlay for {} (ID: {}) at tier {}",
                    route.entity().getName().getString(), route.entity().getId(), route.damageTier());

        } catch (Exception e) {
            VisualHealth.LOGGER.error("Failed to render fallback overlay for {}: {}",
                    route.entity().getName().getString(), e.getMessage());
        }
    }
}
