package win.demistorm.visual_health.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.leo.sableplayerragdoll.mob.block.entity.MobRagdollPartBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import win.demistorm.visual_health.client.compat.SableCompat;

@Mixin(targets = "dev.leo.sableplayerragdoll.mob.client.MobRagdollPartBlockEntityRenderer")
public class CompatSableMobRagdollMixin {

    @Inject(
            method = "render(Ldev/leo/sableplayerragdoll/mob/block/entity/MobRagdollPartBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("HEAD")
    )
    private void visualhealth$begin(MobRagdollPartBlockEntity blockEntity, float partialTick, PoseStack poseStack,
                                    MultiBufferSource bufferSource, int packedLight, int packedOverlay, CallbackInfo ci) {
        SableCompat.beginMob(blockEntity);
    }

    @Inject(
            method = "render(Ldev/leo/sableplayerragdoll/mob/block/entity/MobRagdollPartBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("RETURN")
    )
    private void visualhealth$end(MobRagdollPartBlockEntity blockEntity, float partialTick, PoseStack poseStack,
                                  MultiBufferSource bufferSource, int packedLight, int packedOverlay, CallbackInfo ci) {
        SableCompat.end();
    }
}
