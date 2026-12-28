package win.demistorm.visual_health.client.mixin;

import org.objectweb.asm.tree.ClassNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.service.MixinService;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class VisualHealthMixinConfigPlugin implements IMixinConfigPlugin {

    private static final Logger LOGGER = LoggerFactory.getLogger("VisualHealthMixin");

    // Physics or Compat mixins hook into optional mods
    private static final Map<String, String> COMPAT_NAMES = Map.of(
            "CompatBufferSourceMixin", "Iris/ImmediatelyFast",
            "CompatSableMobRagdollMixin", "Sable Ragdolls",
            "CompatSablePlayerRagdollMixin", "Sable Ragdolls",
            "PhysicsModCompatMixin", "Physics Mod",
            "PhysicsTextureHelperMixin", "Physics Mod"
    );

    // Mixins whose target class only exists from one Minecraft version on
    private static final Set<String> VERSIONED_NAMES = Set.of("TextureResourcesMixin");

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        String simpleName = mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1);
        String compatName = COMPAT_NAMES.get(simpleName);
        if (compatName != null) {
            LOGGER.info("Compat mixin applied: {} -> {} (for {})", simpleName, targetClassName, compatName);
        }
    }

    @Override
    public void onLoad(String mixinPackage) {}

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        String simpleName = mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1);
        if (simpleName.startsWith("Physics") || simpleName.startsWith("Compat")) {
            if (!isPresent(targetClassName)) {
                LOGGER.info("Skipping compat mixin '{}' ({} not installed)", mixinClassName,
                        COMPAT_NAMES.getOrDefault(simpleName, "optional mod"));
                return false;
            }
        }
        if (VERSIONED_NAMES.contains(simpleName) && !isPresent(targetClassName)) {
            LOGGER.info("Skipping mixin '{}' ({} not present on this version)", mixinClassName, targetClassName);
            return false;
        }
        return true;
    }

    private static boolean isPresent(String className) {
        try {
            MixinService.getService().getBytecodeProvider().getClassNode(className);
            return true;
        } catch (ClassNotFoundException | IOException e) {
            return false;
        }
    }
}
