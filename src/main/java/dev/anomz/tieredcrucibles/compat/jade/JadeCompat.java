package dev.anomz.tieredcrucibles.compat.jade;

import dev.anomz.tieredcrucibles.CrucibleConfig;
import dev.anomz.tieredcrucibles.TieredCrucibles;
import dev.anomz.tieredcrucibles.block.CrucibleBlock;
import dev.anomz.tieredcrucibles.block.CrucibleBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

@WailaPlugin(TieredCrucibles.MOD_ID)
public class JadeCompat implements IWailaPlugin {
    private static final ResourceLocation UID = TieredCrucibles.id("crucible");

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(Provider.INSTANCE, CrucibleBlockEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(Provider.INSTANCE, CrucibleBlock.class);
    }

    private enum Provider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override
        public ResourceLocation getUid() {
            return UID;
        }

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            if (!(accessor.getBlockEntity() instanceof CrucibleBlockEntity be)) return;
            int heat = be.currentHeat();
            data.putInt("Heat", heat);
            data.putDouble("Rate", be.meltRate(heat));
            data.putInt("Solid", be.solidAmount());
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            if (!(accessor.getBlockEntity() instanceof CrucibleBlockEntity be)) return;
            CompoundTag data = accessor.getServerData();
            tooltip.add(Component.translatable("jade.tieredcrucibles.tier", be.tier().displayName()).withStyle(ChatFormatting.GRAY));

            int heat = data.getInt("Heat");
            int minHeat = CrucibleConfig.SPEC.isLoaded() ? be.tier().config().minHeat().get() : 0;
            if (heat <= 0) {
                tooltip.add(Component.translatable("jade.tieredcrucibles.no_heat").withStyle(ChatFormatting.RED));
            } else if (heat < minHeat) {
                tooltip.add(Component.translatable("jade.tieredcrucibles.heat_low", heat, minHeat).withStyle(ChatFormatting.RED));
            } else {
                tooltip.add(Component.translatable("jade.tieredcrucibles.heat", heat).withStyle(ChatFormatting.GOLD));
            }

            int solid = data.getInt("Solid");
            if (solid > 0) {
                ItemStack item = be.solidItem();
                Component name = item.isEmpty() ? Component.translatable("jade.tieredcrucibles.solid_generic") : item.getHoverName();
                tooltip.add(Component.translatable("jade.tieredcrucibles.solid", name, solid));
                double rate = data.getDouble("Rate");
                if (rate > 0) {
                    tooltip.add(Component.translatable("jade.tieredcrucibles.rate", String.format("%.1f", rate)).withStyle(ChatFormatting.GRAY));
                }
            }
        }
    }
}
