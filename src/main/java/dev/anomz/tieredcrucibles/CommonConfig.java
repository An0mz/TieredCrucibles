package dev.anomz.tieredcrucibles;

import java.util.LinkedHashMap;
import java.util.Map;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class CommonConfig {
    public static final ModConfigSpec SPEC;
    public static final Map<CrucibleTier, ModConfigSpec.BooleanValue> ENABLED = new LinkedHashMap<>();

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.comment("Disabled tiers lose their recipe and are hidden from JEI and the creative tab.",
                "The next tier up is then crafted from the closest enabled tier below it.",
                "Crucibles already placed in a world keep working. Needs a restart.").push("tiers");
        for (CrucibleTier tier : CrucibleTier.all()) {
            ENABLED.put(tier, b.define(tier.getSerializedName(), true));
        }
        b.pop();
        SPEC = b.build();
    }

    private CommonConfig() {}
}
