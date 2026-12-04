package dev.anomz.tieredcrucibles.block;

import dev.anomz.tieredcrucibles.CrucibleConfig;
import dev.anomz.tieredcrucibles.CrucibleTier;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

public class CrucibleBlockItem extends BlockItem {
    private final CrucibleTier tier;

    public CrucibleBlockItem(Block block, CrucibleTier tier, Properties properties) {
        super(block, properties);
        this.tier = tier;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.tieredcrucibles.tier", tier.displayName()).withStyle(ChatFormatting.GRAY));
        if (!CrucibleConfig.SPEC.isLoaded()) return;
        CrucibleConfig.TierValues cfg = tier.config();
        tooltip.add(Component.translatable("tooltip.tieredcrucibles.capacity", cfg.capacity().get()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.tieredcrucibles.speed", String.format("%.2f", cfg.speed().get())).withStyle(ChatFormatting.GRAY));
        if (cfg.minHeat().get() > 0)
            tooltip.add(Component.translatable("tooltip.tieredcrucibles.min_heat", cfg.minHeat().get()).withStyle(ChatFormatting.GOLD));
        if (cfg.usesEnergy())
            tooltip.add(Component.translatable("tooltip.tieredcrucibles.energy", cfg.energyPerTick().get()).withStyle(ChatFormatting.RED));
        if (cfg.usesEnergy() && cfg.energyHeat().get() > 0)
            tooltip.add(Component.translatable("tooltip.tieredcrucibles.energy_heat", cfg.energyHeat().get()).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.tieredcrucibles.hint").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }
}
