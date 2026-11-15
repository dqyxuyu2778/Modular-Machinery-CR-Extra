package dev.mmcrextra.client;
@net.neoforged.fml.common.EventBusSubscriber(modid="mmcr_extra",bus=net.neoforged.fml.common.EventBusSubscriber.Bus.MOD,value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class ExtraClient {
 @net.neoforged.bus.api.SubscribeEvent public static void screens(net.neoforged.neoforge.client.event.RegisterMenuScreensEvent e){e.register(dev.mmcrextra.MissionContent.PORT_MENU.get(),PortScreen::new);if(dev.mmcrextra.Integrations.has("ae2")){MEOutputScreen.register(e);ExtraPatternScreen.register(e);}}
}
