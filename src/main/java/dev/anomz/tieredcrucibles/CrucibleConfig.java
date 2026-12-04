package dev.anomz.tieredcrucibles;

import java.util.EnumMap;
import java.util.Map;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class CrucibleConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue BASE_MELT_RATE;
    public static final ModConfigSpec.BooleanValue SNEAK_INSERTS_STACK;
    public static final ModConfigSpec.ConfigValue<java.util.List<? extends String>> HEAT_OVERRIDES;
    public static final ModConfigSpec.DoubleValue HEAT_MULTIPLIER;
    public static final ModConfigSpec.BooleanValue HOT_FLUID_BURNS;
    public static final ModConfigSpec.IntValue BURN_TEMPERATURE;
    public static final ModConfigSpec.BooleanValue ACCEPT_DROPPED_ITEMS;
    public static final Map<CrucibleTier, TierValues> TIERS = new EnumMap<>(CrucibleTier.class);

    public record TierValues(
            ModConfigSpec.IntValue capacity,
            ModConfigSpec.DoubleValue speed,
            ModConfigSpec.IntValue minHeat,
            ModConfigSpec.IntValue energyPerTick,
            ModConfigSpec.IntValue energyCapacity,
            ModConfigSpec.IntValue energyHeat) {
        public boolean usesEnergy() {
            return energyPerTick.get() > 0;
        }
    }

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("general");
        BASE_MELT_RATE = b.comment("mB of solid melted per tick, per point of heat, before the tier speed multiplier.",
                        "Melt rate = heat * base_melt_rate * tier speed. Example: lava below (heat 3) in a fired crucible = 3 mB/t.")
                .defineInRange("base_melt_rate", 1.0, 0.0, 1000.0);
        SNEAK_INSERTS_STACK = b.comment("Sneak + right-click inserts as many items from the held stack as will fit.")
                .define("sneak_inserts_stack", true);
        HOT_FLUID_BURNS = b.comment("Entities inside a crucible holding any amount of a hot fluid (like lava) catch fire and take damage.")
                .define("hot_fluid_burns", true);
        BURN_TEMPERATURE = b.comment("Fluid temperature (Kelvin) that counts as hot. Lava is 1300, water is 300.")
                .defineInRange("burn_temperature", 1000, 0, 100_000);
        ACCEPT_DROPPED_ITEMS = b.comment("Meltable items dropped into a crucible are pulled in automatically.")
                .define("accept_dropped_items", true);
        b.pop();

        b.push("heat");
        HEAT_OVERRIDES = b.comment("Heat overrides. These win over the heat_sources data map (datapacks/KubeJS).",
                        "Format: \"block_id=heat\" or \"#block_tag=heat\". Use 0 to turn a heat source off.",
                        "Example: [\"minecraft:lava=10\", \"#minecraft:campfires=4\", \"mekanism:heat_generator=6\", \"minecraft:torch=0\"]")
                .defineListAllowEmpty("overrides", java.util.List.of(), () -> "minecraft:lava=10",
                        o -> o instanceof String s && s.indexOf('=') > 0);
        HEAT_MULTIPLIER = b.comment("Every heat value is multiplied by this (after overrides). Fractions are rounded down, min 1 for any source.")
                .defineInRange("multiplier", 1.0, 0.0, 1000.0);
        b.pop();

        for (CrucibleTier tier : CrucibleTier.values()) {
            b.push(tier.getSerializedName());
            TIERS.put(tier, new TierValues(
                    b.comment("Capacity in mB. Fluid and solids waiting to melt share this space.")
                            .defineInRange("capacity", tier.defaultCapacity, 1000, 1_000_000),
                    b.comment("Melt speed multiplier.")
                            .defineInRange("speed", tier.defaultSpeed, 0.0, 1000.0),
                    b.comment("Minimum heat below the crucible required before it melts anything.")
                            .defineInRange("min_heat", 0, 0, 10_000),
                    b.comment("Forge Energy (FE) consumed every tick while melting. 0 = no power needed.",
                                    "When > 0 the crucible accepts FE from any side and stops melting when it runs dry.")
                            .defineInRange("energy_per_tick", tier.defaultEnergyPerTick, 0, 1_000_000),
                    b.comment("Internal FE buffer size (only used when energy_per_tick > 0).")
                            .defineInRange("energy_capacity", 100_000, 1, Integer.MAX_VALUE),
                    b.comment("Heat the crucible gets from power while it has enough FE (energy_per_tick > 0).",
                                    "Adds to any heat source below. With this > 0 the crucible works with no heat source at all (energy only).")
                            .defineInRange("energy_heat", 0, 0, 10_000)));
            b.pop();
        }
        SPEC = b.build();
    }

    private CrucibleConfig() {}
}
