package com.example.worklight;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/**
 * 客户端专用：染色处理 + RGB 渲染器注册（服务端不会加载这个类）。
 */
@EventBusSubscriber(modid = Worklight.MOD_ID, value = Dist.CLIENT)
public final class WorklightClient {

    private WorklightClient() {
    }

    @SubscribeEvent
    public static void onRegisterBlockColors(RegisterColorHandlersEvent.Block event) {
        ModBlocks.registerBlockColors(event);
    }

    @SubscribeEvent
    public static void onRegisterItemColors(RegisterColorHandlersEvent.Item event) {
        ModBlocks.registerItemColors(event);
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.LAMP.get(), LampGlowRenderer::new);
    }
}
