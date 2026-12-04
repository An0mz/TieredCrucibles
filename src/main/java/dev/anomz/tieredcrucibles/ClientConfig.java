package dev.anomz.tieredcrucibles;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class ClientConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue SHOW_HEAT_TOOLTIP;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        SHOW_HEAT_TOOLTIP = b.comment("Show \"Crucible heat: N\" on heat source item tooltips.")
                .define("show_heat_tooltip", true);
        SPEC = b.build();
    }

    private ClientConfig() {}
}
