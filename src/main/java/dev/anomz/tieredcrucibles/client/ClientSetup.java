package dev.anomz.tieredcrucibles.client;

import dev.anomz.tieredcrucibles.TieredCrucibles;
import dev.anomz.tieredcrucibles.registry.ModRegistry;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.minecraft.util.FastColor;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

@EventBusSubscriber(modid = TieredCrucibles.MOD_ID, value = Dist.CLIENT)
public final class ClientSetup {
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModRegistry.CRUCIBLE_BE.get(), CrucibleRenderer::new);
    }

    @SubscribeEvent
    public static void blockColors(RegisterColorHandlersEvent.Block event) {
        ModRegistry.CRUCIBLES.forEach((tier, block) -> {
            if (tier.color != -1) event.register((state, level, pos, tint) -> FastColor.ARGB32.opaque(tier.color), block.get());
        });
    }

    @SubscribeEvent
    public static void itemColors(RegisterColorHandlersEvent.Item event) {
        ModRegistry.CRUCIBLE_ITEMS.forEach((tier, item) -> {
            if (tier.color != -1) event.register((stack, tint) -> FastColor.ARGB32.opaque(tier.color), item.get());
        });
    }

    private ClientSetup() {}
}
