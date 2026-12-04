package dev.anomz.tieredcrucibles;

import com.mojang.serialization.Codec;
import net.minecraft.network.chat.Component;
import javax.annotation.Nullable;
import net.minecraft.util.StringRepresentable;
import net.neoforged.fml.ModList;

public enum CrucibleTier implements StringRepresentable {
    FIRED("fired", 4000, 1.0, 0, null),
    COPPER("copper", 6000, 1.5, 0, null),
    IRON("iron", 8000, 2.0, 0, null),
    GOLD("gold", 12000, 3.0, 0, null),
    DIAMOND("diamond", 16000, 4.0, 0, null),
    NETHERITE("netherite", 32000, 6.0, 0, null),
    ALLTHEMODIUM("allthemodium", 64000, 10.0, 250, "allthemodium");

    public static final Codec<CrucibleTier> CODEC = StringRepresentable.fromEnum(CrucibleTier::values);

    private final String name;
    final int defaultCapacity;
    final double defaultSpeed;
    final int defaultEnergyPerTick;
    @Nullable
    private final String requiredMod;

    CrucibleTier(String name, int capacity, double speed, int energyPerTick, @Nullable String requiredMod) {
        this.name = name;
        this.defaultCapacity = capacity;
        this.defaultSpeed = speed;
        this.defaultEnergyPerTick = energyPerTick;
        this.requiredMod = requiredMod;
    }

    public boolean isAvailable() {
        return requiredMod == null || ModList.get().isLoaded(requiredMod);
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    public boolean atLeast(CrucibleTier other) {
        return ordinal() >= other.ordinal();
    }

    public Component displayName() {
        return Component.translatable("tier.tieredcrucibles." + name);
    }

    public int defaultCapacityForInit() {
        return defaultCapacity;
    }

    public CrucibleConfig.TierValues config() {
        return CrucibleConfig.TIERS.get(this);
    }
}
