package dev.anomz.tieredcrucibles.client;

import dev.anomz.tieredcrucibles.ClientConfig;
import dev.anomz.tieredcrucibles.HeatSources;
import dev.anomz.tieredcrucibles.TieredCrucibles;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@EventBusSubscriber(modid = TieredCrucibles.MOD_ID, value = Dist.CLIENT)
public final class HeatTooltip {
    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        if (!ClientConfig.SHOW_HEAT_TOOLTIP.get() || event.getEntity() == null) return;
        int heat = 0;
        if (event.getItemStack().getItem() instanceof BlockItem bi) {
            heat = HeatSources.displayHeat(bi.getBlock());
        } else if (event.getItemStack().getItem() instanceof BucketItem bucket) {
            heat = HeatSources.displayHeat(bucket.content.defaultFluidState().createLegacyBlock().getBlock());
        }
        if (heat > 0) {
            event.getToolTip().add(Component.translatable("tooltip.tieredcrucibles.heat_source", heat).withStyle(ChatFormatting.GOLD));
        }
    }

    private HeatTooltip() {}
}
