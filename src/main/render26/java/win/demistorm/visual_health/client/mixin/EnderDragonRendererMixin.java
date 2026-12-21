package win.demistorm.visual_health.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.monster.dragon.EnderDragonModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EnderDragonRenderer;
import net.minecraft.client.renderer.entity.state.EnderDragonRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import win.demistorm.visual_health.VisualHealth;
import win.demistorm.visual_health.client.damagestate.EntityHealthTracker;
import win.demistorm.visual_health.client.renderer.DamageOverlayRouter;

@Mixin(EnderDragonRenderer.class)
public abstract class EnderDragonRendererMixin {

    @Shadow
    private EnderDragonModel model;

    @Unique
    private EnderDragon visualhealth$currentDragon;

    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void visualhealth$trackDragon(EnderDragon dragon, EnderDragonRenderState state,
                                           float partialTick, CallbackInfo ci) {
        EntityHealthTracker.updateEntityDamageTier(dragon);
        visualhealth$currentDragon = dragon;
    }

    @Inject(method = "submit", at = @At("HEAD"))
    private void visualhealth$setupSubmit(EnderDragonRenderState state, PoseStack poseStack,
                                           SubmitNodeCollector submitNodeCollector,
                                           CameraRenderState cameraRenderState, CallbackInfo ci) {
        if (visualhealth$currentDragon != null) {
            EntityHealthTracker.setCurrentRenderEntity(visualhealth$currentDragon);
            EntityHealthTracker.setCurrentRenderTexture(DamageOverlayRouter.DRAGON_TEXTURE);
        }
    }

    @Inject(method = "submit", at = @At("RETURN"))
    private void visualhealth$cleanup(CallbackInfo ci) {
        EntityHealthTracker.clearCurrentRenderEntity();
        EntityHealthTracker.clearCurrentRenderTexture();
        visualhealth$currentDragon = null;
    }

    @Inject(
            method = "submit",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/vertex/PoseStack;popPose()V"
            )
    )
    private void visualhealth$renderWounds(EnderDragonRenderState state, PoseStack poseStack,
                                            SubmitNodeCollector submitNodeCollector,
                                            CameraRenderState cameraRenderState, CallbackInfo ci) {
        if (visualhealth$currentDragon == null) return;

        DamageOverlayRouter.Route route = DamageOverlayRouter.routeDragon(visualhealth$currentDragon, state.deathTime > 0.0F);
        if (route == null) return;

        int entityId = route.entity().getId();
        int damageTier = route.damageTier();

        try {
            Identifier woundTexture = route.woundTexture();

            RenderType renderType = RenderTypes.entityTranslucentEmissive(woundTexture);

            submitNodeCollector.order(0).submitModel(
                    this.model, state, poseStack, renderType,
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                    -1, null, 0, null);

            VisualHealth.LOGGER.debug("Rendered emissive dragon wounds (ID: {}) at tier {}",
                    entityId, damageTier);
        } catch (Exception e) {
            VisualHealth.LOGGER.error("Failed to render dragon wounds: {}", e.getMessage());
        }
    }
}
