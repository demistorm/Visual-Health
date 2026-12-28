package win.demistorm.visual_health.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.leo.sableplayerragdoll.block.entity.RagdollPartBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import win.demistorm.visual_health.client.compat.SableCompat;

@Mixin(targets = "dev.leo.sableplayerragdoll.neoforge.client.RagdollPartBlockEntityRenderer")
public class CompatSablePlayerRagdollMixin {

    @Inject(
            method = "render(Ldev/leo/sableplayerragdoll/block/entity/RagdollPartBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("HEAD")
    )
    private void visualhealth$begin(RagdollPartBlockEntity blockEntity, float partialTick, PoseStack poseStack,
                                    MultiBufferSource bufferSource, int packedLight, int packedOverlay, CallbackInfo ci) {
        SableCompat.beginPlayer(blockEntity);
    }

    @Inject(
            method = "render(Ldev/leo/sableplayerragdoll/block/entity/RagdollPartBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("RETURN")
    )
    private void visualhealth$end(RagdollPartBlockEntity blockEntity, float partialTick, PoseStack poseStack,
                                  MultiBufferSource bufferSource, int packedLight, int packedOverlay, CallbackInfo ci) {
        SableCompat.end();
    }
}
