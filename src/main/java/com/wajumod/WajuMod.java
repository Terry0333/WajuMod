package com.wajumod;

import com.wajumod.client.PeacockGlareOverlay;
import com.wajumod.client.PeacockLightRenderer;
import com.wajumod.client.PlushieCarrierRenderer;
import com.wajumod.client.PlushieEntityRenderer;
import com.wajumod.client.PlushiePairingRegistry;
import com.wajumod.client.PlushieSocialManager;
import com.wajumod.client.ShoulderPlushieClientState;
import com.wajumod.client.ShoulderPlushieLayer;
import com.wajumod.client.SpeakerSoundManager;
import com.wajumod.config.WajuClientConfig;
import com.wajumod.network.ModNetwork;
import com.wajumod.registry.ModBlockEntities;
import com.wajumod.registry.ModBlocks;
import com.wajumod.registry.ModCreativeTabs;
import com.wajumod.registry.ModEntities;
import com.wajumod.registry.ModItems;
import com.wajumod.registry.ModSounds;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(WajuMod.MOD_ID)
public class WajuMod {
    public static final String MOD_ID = "wajumod";

    public WajuMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModEntities.ENTITY_TYPES.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModSounds.SOUND_EVENTS.register(modEventBus);
        ModCreativeTabs.CREATIVE_MODE_TABS.register(modEventBus);

        modEventBus.addListener(this::commonSetup);

        // Register Client Config (includes Eye-Safe Mode / Reduced Flicker toggle!)
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, WajuClientConfig.SPEC);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(ModNetwork::register);
    }

    @Mod.EventBusSubscriber(modid = MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientModEvents {
        @SubscribeEvent
        public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(ModEntities.PLUSHIE.get(), PlushieEntityRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.PLUSHIE_CARRIER.get(), PlushieCarrierRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.PEACOCK_LIGHT.get(), PeacockLightRenderer::new);
        }

        @SubscribeEvent
        public static void addPlayerLayers(EntityRenderersEvent.AddLayers event) {
            for (String skin : event.getSkins()) {
                LivingEntityRenderer<?, ?> renderer = event.getSkin(skin);
                if (renderer instanceof PlayerRenderer playerRenderer) {
                    playerRenderer.addLayer(new ShoulderPlushieLayer(playerRenderer));
                }
            }
        }

        @SubscribeEvent
        public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
            event.register(PeacockGlareOverlay.TOGGLE_EYE_SAFE_KEY);
            event.register(ShoulderPlushieClientState.DISMOUNT_SHOULDER_KEY);
        }

        @SubscribeEvent
        public static void registerClientReloadListeners(RegisterClientReloadListenersEvent event) {
            // F3+T hot-reloads editable config/wajumod_pairings.json!
            event.registerReloadListener((ResourceManagerReloadListener) rm -> PlushiePairingRegistry.reload());
        }
    }

    @Mod.EventBusSubscriber(modid = MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static class ClientForgeEvents {
        @SubscribeEvent
        public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
            SpeakerSoundManager.stopAll();
            PeacockGlareOverlay.reset();
            PlushieSocialManager.reset();
            ShoulderPlushieClientState.clear();
        }
    }
}
