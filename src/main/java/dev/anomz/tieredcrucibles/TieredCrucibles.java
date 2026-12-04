package dev.anomz.tieredcrucibles;

import dev.anomz.tieredcrucibles.block.CrucibleBlockEntity;
import dev.anomz.tieredcrucibles.registry.ModRegistry;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

@Mod(TieredCrucibles.MOD_ID)
public final class TieredCrucibles {
    public static final String MOD_ID = "tieredcrucibles";

    public TieredCrucibles(IEventBus modBus, ModContainer container) {
        CustomTiers.load();
        ModRegistry.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, CrucibleConfig.SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        container.registerConfig(ModConfig.Type.COMMON, CommonConfig.SPEC);
        modBus.addListener(TieredCrucibles::registerDataMaps);
        modBus.addListener(TieredCrucibles::registerCapabilities);
        modBus.addListener(CustomTiers::addPacks);
        modBus.addListener(net.neoforged.fml.event.config.ModConfigEvent.Loading.class, HeatSources::onConfig);
        modBus.addListener(net.neoforged.fml.event.config.ModConfigEvent.Reloading.class, HeatSources::onConfig);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    private static void registerDataMaps(RegisterDataMapTypesEvent event) {
        event.register(HeatSources.DATA_MAP);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        var type = ModRegistry.CRUCIBLE_BE.get();
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, type, (be, side) -> be.fluidHandler());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, type, (be, side) -> be.itemHandler());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, type, CrucibleBlockEntity::energyHandler);
    }
}
