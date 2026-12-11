package com.github.alexthe666.citadel.client;

import com.github.alexthe666.citadel.client.shader.CitadelInternalShaders;
import com.github.alexthe666.citadel.client.port.TabulaPreviewRenderer;
import com.github.alexthe666.citadel.client.port.TabulaPreviewState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterPictureInPictureRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;

@EventBusSubscriber(modid = "citadel", value = Dist.CLIENT)
public class ClientEvents {
    @SubscribeEvent public static void registerShaders(RegisterRenderPipelinesEvent event) {
        event.registerPipeline(CitadelInternalShaders.getRenderTypeRainbowAura());
        event.registerPipeline(CitadelItemstackRenderer.iconPipeline());
        event.registerPipeline(com.github.alexthe666.citadel.client.shader.PostEffectRegistry.compositePipeline());
    }
    @SubscribeEvent public static void registerPreviews(RegisterPictureInPictureRenderersEvent event) {
        event.register(TabulaPreviewState.class, TabulaPreviewRenderer::new);
    }
    @SubscribeEvent public static void registerItemModels(net.neoforged.neoforge.client.event.RegisterItemModelsEvent event) {
        event.register(net.minecraft.resources.Identifier.parse("citadel:custom_display"), CitadelItemstackRenderer.Unbaked.MAP_CODEC);
    }

    @SubscribeEvent public static void logout(net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut event) {
        com.github.alexthe666.citadel.client.port.GuideRecipeClientCache.clear();
        com.github.alexthe666.citadel.client.shader.PostEffectRegistry.clear();
    }
    @SubscribeEvent public static void login(net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingIn event) {
        com.github.alexthe666.citadel.client.port.GuideRecipeClientCache.clear();
    }

}
