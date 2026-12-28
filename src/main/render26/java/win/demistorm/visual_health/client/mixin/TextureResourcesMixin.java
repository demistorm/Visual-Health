package win.demistorm.visual_health.client.mixin;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.textures.GpuSampler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import win.demistorm.visual_health.client.texture.GameTextures;

import java.util.function.Supplier;

// Target class exists on 26.4+ (the config plugin skips the mixin before that)
@Mixin(targets = "net.minecraft.client.renderer.texture.TextureResources")
public class TextureResourcesMixin {

    @Inject(method = "from2dImage(Ljava/util/function/Supplier;Lcom/mojang/blaze3d/platform/NativeImage;Lcom/mojang/renderpearl/api/textures/GpuSampler;)Lnet/minecraft/client/renderer/texture/TextureResources;",
            at = @At("RETURN"))
    private static void visualhealth$keepCopy(Supplier<String> label, NativeImage image, GpuSampler sampler, CallbackInfoReturnable<?> cir) {
        GameTextures.keepCopy(label.get(), image, cir.getReturnValue());
    }
}
