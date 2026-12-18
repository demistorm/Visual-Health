package win.demistorm.visual_health.neoforge.client;

import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
//? if >=1.21.2 {
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
//?}
//? if <=1.21.1 {
/*import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
*///?}
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import win.demistorm.visual_health.VisualHealth;
import win.demistorm.visual_health.client.command.SaveDamageCommand;
import win.demistorm.visual_health.client.VisualHealthClient;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

// NeoForge client initialization
public class NeoClient {

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(NeoClient::onClientSetup);

        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> {
            SaveDamageCommand.register(event.getDispatcher());
        });

        //? if <=1.21.1 {
        /*modEventBus.addListener(NeoClient::onRegisterReloadListeners);
        *///?} else {
        modEventBus.addListener((AddClientReloadListenersEvent event) -> {
            VisualHealth.LOGGER.info("Registering Visual Health reload listener");

            Identifier listenerId = Identifier.fromNamespaceAndPath(
                    VisualHealth.MOD_ID,
                    "texture_reload"
            );

            event.addListener(listenerId, (sharedState,
                                           backgroundExecutor,
                                           preparationBarrier,
                                           gameExecutor) ->
                    preparationBarrier.wait(null).thenRunAsync(() -> {
                VisualHealth.LOGGER.info("Resource reload triggered - refreshing damage textures");
                VisualHealthClient.onResourcesReloaded();
            }, gameExecutor));
        });
        //?}
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        VisualHealth.LOGGER.info("NeoForge client initialization starting");

        VisualHealthClient.initializeClient();
        VisualHealthClient.registerDamageLayers();

        VisualHealth.LOGGER.info("Hooked NeoForge reload listener registration");

        VisualHealth.LOGGER.info("NeoForge client initialization complete");
    }

    //? if <=1.21.1 {
    /*private static void onRegisterReloadListeners(RegisterClientReloadListenersEvent event) {
        VisualHealth.LOGGER.info("Registering Visual Health reload listener");

        event.registerReloadListener(new PreparableReloadListener() {
            @Override
            public CompletableFuture<Void> reload(PreparationBarrier preparationBarrier, ResourceManager resourceManager, ProfilerFiller prepareProfiler, ProfilerFiller applyProfiler, Executor backgroundExecutor, Executor gameExecutor) {
                return preparationBarrier.wait(null).thenRunAsync(() -> {
                    VisualHealth.LOGGER.info("Resource reload triggered - refreshing damage textures");
                    VisualHealthClient.onResourcesReloaded();
                }, gameExecutor);
            }
        });
    }
    *///?}
}
