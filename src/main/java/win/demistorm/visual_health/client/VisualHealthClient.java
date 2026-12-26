package win.demistorm.visual_health.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import win.demistorm.visual_health.client.renderer.DamageOverlayLayer;
import win.demistorm.visual_health.client.renderer.WoundAssetSelector;

public class VisualHealthClient {

    private static final Logger log = LogManager.getLogger(VisualHealthClient.class);
    private static boolean initialized = false;

    public static void initializeClient() {
        if (initialized) {
            log.warn("Visual Health client already initialized, skipping");
            return;
        }

        log.info("Visual Health (CLIENT) starting!");

        win.demistorm.visual_health.ConfigHelper.loadOrCreate();

        log.info("Visual Health wound textures will load on first use");

        initialized = true;
        log.info("Visual Health client initialization complete!");
    }

    public static void onResourcesReloaded() {
        log.info("Visual Health detected resource reload, performing full reset");

        registerDamageLayers();

        win.demistorm.visual_health.client.entitymappings.EntityDamageColors.applyUserOverrides(
                win.demistorm.visual_health.ConfigHelper.INSTANCE.colorOverrides);

        win.demistorm.visual_health.client.texture.WoundTextureGenerator.clearAllCaches();
        win.demistorm.visual_health.client.texture.SkinColorSampler.clearCache();

        WoundAssetSelector.cleanup();

        try {
            WoundAssetSelector.loadTextures();
            log.info("Visual Health reloaded wound textures successfully");
        } catch (Exception e) {
            log.error("Failed to reload wound textures", e);
        }

        log.debug("Resource reload detected, full reset complete");
    }

    @SuppressWarnings({"rawtypes"})
    private static void registerDamageLayers() {
        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();

        if (dispatcher == null || dispatcher.renderers.isEmpty()) {
            log.warn("Entity renderers missing after resource reload, damage overlay layers not registered");
            return;
        }

        int layersAdded = 0;
        int renderersProcessed = 0;

        log.debug("Found {} entity renderers in renderers map", dispatcher.renderers.size());

        for (Object renderer : dispatcher.renderers.values()) {
            if (renderer instanceof LivingEntityRenderer livingRenderer) {
                addLayerToRenderer(livingRenderer);
                layersAdded++;
            }
            renderersProcessed++;
        }

        log.debug("Found {} player renderers in playerRenderers map", dispatcher.playerRenderers.size());

        for (Object renderer : dispatcher.playerRenderers.values()) {
            if (renderer instanceof LivingEntityRenderer livingRenderer) {
                addLayerToRenderer(livingRenderer);
                layersAdded++;
            }
            renderersProcessed++;
        }

        log.info("Visual Health registered {} emissive damage overlay layers across {} renderers",
                layersAdded, renderersProcessed);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void addLayerToRenderer(LivingEntityRenderer renderer) {
        renderer.layers.add(new DamageOverlayLayer(renderer));
    }
}
