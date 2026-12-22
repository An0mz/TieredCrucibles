package dev.anomz.tieredcrucibles;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.fml.ModList;

public final class CrucibleTier {
    private static final List<CrucibleTier> ALL = new ArrayList<>();
    private static final Map<String, CrucibleTier> BY_NAME = new HashMap<>();

    public static final CrucibleTier FIRED = add(new CrucibleTier("fired", 4000, 1.0, 0, null, 1.5f, 6f, SoundType.STONE, MapColor.TERRACOTTA_ORANGE, false, false, -1), null);
    public static final CrucibleTier COPPER = add(new CrucibleTier("copper", 6000, 1.5, 0, null, 3f, 6f, SoundType.COPPER, MapColor.COLOR_ORANGE, false, false, -1), null);
    public static final CrucibleTier IRON = add(new CrucibleTier("iron", 8000, 2.0, 0, null, 5f, 6f, SoundType.METAL, MapColor.METAL, false, false, -1), null);
    public static final CrucibleTier GOLD = add(new CrucibleTier("gold", 12000, 3.0, 0, null, 3f, 6f, SoundType.METAL, MapColor.GOLD, false, false, -1), null);
    public static final CrucibleTier DIAMOND = add(new CrucibleTier("diamond", 16000, 4.0, 0, null, 5f, 6f, SoundType.METAL, MapColor.DIAMOND, false, false, -1), null);
    public static final CrucibleTier NETHERITE = add(new CrucibleTier("netherite", 32000, 6.0, 0, null, 30f, 1200f, SoundType.NETHERITE_BLOCK, MapColor.COLOR_BLACK, true, false, -1), null);
    public static final CrucibleTier ALLTHEMODIUM = add(new CrucibleTier("allthemodium", 64000, 10.0, 250, "allthemodium", 50f, 3600f, SoundType.NETHERITE_BLOCK, MapColor.COLOR_YELLOW, true, false, -1), null);

    public static final Codec<CrucibleTier> CODEC = Codec.STRING.comapFlatMap(
            name -> {
                CrucibleTier tier = BY_NAME.get(name);
                return tier != null ? DataResult.success(tier) : DataResult.error(() -> "Unknown crucible tier: " + name);
            },
            CrucibleTier::getSerializedName);
    public static final StreamCodec<ByteBuf, CrucibleTier> STREAM_CODEC = ByteBufCodecs.STRING_UTF8.map(BY_NAME::get, CrucibleTier::getSerializedName);

    private final String name;
    final int defaultCapacity;
    final double defaultSpeed;
    final int defaultEnergyPerTick;
    @Nullable
    private final String requiredMod;
    public final float strength;
    public final float resistance;
    public final SoundType sound;
    public final MapColor mapColor;
    public final boolean fireResistant;
    public final boolean custom;
    public final int color;
    private int order;

    CrucibleTier(String name, int capacity, double speed, int energyPerTick, @Nullable String requiredMod,
                 float strength, float resistance, SoundType sound, MapColor mapColor, boolean fireResistant, boolean custom, int color) {
        this.name = name;
        this.defaultCapacity = capacity;
        this.defaultSpeed = speed;
        this.defaultEnergyPerTick = energyPerTick;
        this.requiredMod = requiredMod;
        this.strength = strength;
        this.resistance = resistance;
        this.sound = sound;
        this.mapColor = mapColor;
        this.fireResistant = fireResistant;
        this.custom = custom;
        this.color = color;
    }

    static CrucibleTier add(CrucibleTier tier, @Nullable CrucibleTier after) {
        if (BY_NAME.putIfAbsent(tier.name, tier) != null) {
            throw new IllegalStateException("Crucible tier '" + tier.name + "' is defined twice");
        }
        int index = after == null ? ALL.size() : ALL.indexOf(after) + 1;
        while (index < ALL.size() && ALL.get(index).custom && tier.custom) index++;
        ALL.add(index, tier);
        for (int i = 0; i < ALL.size(); i++) ALL.get(i).order = i;
        return tier;
    }

    public static List<CrucibleTier> all() {
        return Collections.unmodifiableList(ALL);
    }

    @Nullable
    public static CrucibleTier byName(String name) {
        return BY_NAME.get(name);
    }

    public boolean isAvailable() {
        return requiredMod == null || ModList.get().isLoaded(requiredMod);
    }

    public boolean isEnabled() {
        return isAvailable() && (!CommonConfig.SPEC.isLoaded() || CommonConfig.ENABLED.get(this).get());
    }

    public String getSerializedName() {
        return name;
    }

    public int order() {
        return order;
    }

    public boolean atLeast(CrucibleTier other) {
        return order >= other.order;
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

    @Override
    public String toString() {
        return name;
    }
}
