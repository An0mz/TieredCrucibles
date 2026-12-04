package dev.anomz.tieredcrucibles.compat.kubejs;

import dev.anomz.tieredcrucibles.CustomTiers;
import dev.latvian.mods.kubejs.event.EventGroup;
import dev.latvian.mods.kubejs.event.EventGroupRegistry;
import dev.latvian.mods.kubejs.event.EventHandler;
import dev.latvian.mods.kubejs.event.KubeStartupEvent;
import dev.latvian.mods.kubejs.plugin.KubeJSPlugin;
import dev.latvian.mods.kubejs.script.ScriptType;
import dev.latvian.mods.kubejs.util.JsonUtils;
import dev.latvian.mods.rhino.Context;

public class KubeJSCompat implements KubeJSPlugin {
    private static final EventGroup GROUP = EventGroup.of("TieredCruciblesEvents");
    private static final EventHandler REGISTER_TIERS = GROUP.startup("registerTiers", () -> TierEvent.class);

    @Override
    public void registerEvents(EventGroupRegistry registry) {
        registry.register(GROUP);
    }

    public static void postTierEvent() {
        REGISTER_TIERS.post(ScriptType.STARTUP, new TierEvent());
    }

    public static class TierEvent implements KubeStartupEvent {
        public void create(Context cx, Object tier) {
            CustomTiers.add("KubeJS TieredCruciblesEvents.registerTiers", JsonUtils.of(cx, tier));
        }
    }
}
