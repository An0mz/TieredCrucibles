package dev.anomz.tieredcrucibles.client;

import dev.anomz.tieredcrucibles.TieredCrucibles;
import dev.anomz.tieredcrucibles.registry.ModRegistry;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = TieredCrucibles.MOD_ID, value = Dist.CLIENT)
public final class ClientSetup {
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModRegistry.CRUCIBLE_BE.get(), CrucibleRenderer::new);
    }

    private ClientSetup() {}
}
