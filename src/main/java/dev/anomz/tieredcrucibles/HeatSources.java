package dev.anomz.tieredcrucibles;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import org.slf4j.Logger;

public final class HeatSources {
    private static final Logger LOGGER = LogUtils.getLogger();

    public record HeatSource(int heat) {
        private static final Codec<HeatSource> FULL = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(0, 10_000).fieldOf("heat").forGetter(HeatSource::heat)
        ).apply(i, HeatSource::new));
        public static final Codec<HeatSource> CODEC = Codec.withAlternative(FULL,
                Codec.intRange(0, 10_000).xmap(HeatSource::new, HeatSource::heat));
    }

    public static final DataMapType<Block, HeatSource> DATA_MAP = DataMapType
            .builder(TieredCrucibles.id("heat_sources"), Registries.BLOCK, HeatSource.CODEC)
            .synced(HeatSource.CODEC, false)
            .build();

    private record TagOverride(TagKey<Block> tag, int heat) {}

    private static volatile Map<Block, Integer> blockOverrides = Map.of();
    private static volatile TagOverride[] tagOverrides = new TagOverride[0];

    static void onConfig(ModConfigEvent event) {
        if (event.getConfig().getSpec() == CrucibleConfig.SPEC) reloadOverrides();
    }

    public static void reloadOverrides() {
        if (!CrucibleConfig.SPEC.isLoaded()) return;
        Map<Block, Integer> blocks = new IdentityHashMap<>();
        List<TagOverride> tags = new ArrayList<>();
        for (String entry : CrucibleConfig.HEAT_OVERRIDES.get()) {
            int eq = entry.lastIndexOf('=');
            String key = entry.substring(0, eq).trim();
            int heat;
            try {
                heat = Math.max(0, Integer.parseInt(entry.substring(eq + 1).trim()));
            } catch (NumberFormatException e) {
                LOGGER.warn("[tieredcrucibles] Bad heat override '{}': heat must be a whole number", entry);
                continue;
            }
            boolean isTag = key.startsWith("#");
            ResourceLocation id = ResourceLocation.tryParse(isTag ? key.substring(1) : key);
            if (id == null) {
                LOGGER.warn("[tieredcrucibles] Bad heat override '{}': invalid id", entry);
            } else if (isTag) {
                tags.add(new TagOverride(TagKey.create(Registries.BLOCK, id), heat));
            } else {
                BuiltInRegistries.BLOCK.getOptional(id).ifPresentOrElse(b -> blocks.put(b, heat),
                        () -> LOGGER.warn("[tieredcrucibles] Heat override '{}': no such block (mod missing?)", entry));
            }
        }
        blockOverrides = blocks;
        tagOverrides = tags.toArray(new TagOverride[0]);
    }

    public static int heatAt(Level level, BlockPos pos) {
        return heatOf(level.getBlockState(pos));
    }

    public static int heatOf(BlockState state) {
        if (state.isAir()) return 0;
        if (state.hasProperty(BlockStateProperties.LIT) && !state.getValue(BlockStateProperties.LIT)) return 0;
        int base = baseHeat(state.getBlock(), state);
        return base <= 0 ? 0 : scale(base);
    }

    public static int displayHeat(Block block) {
        int base = baseHeat(block, block.defaultBlockState());
        return base <= 0 ? 0 : scale(base);
    }

    private static int baseHeat(Block block, BlockState state) {
        Integer override = blockOverrides.get(block);
        if (override != null) return override;
        TagOverride[] tags = tagOverrides;
        for (int i = 0; i < tags.length; i++) {
            if (state.is(tags[i].tag())) return tags[i].heat();
        }
        HeatSource source = state.getBlockHolder().getData(DATA_MAP);
        return source == null ? 0 : source.heat();
    }

    private static int scale(int base) {
        double mult = CrucibleConfig.SPEC.isLoaded() ? CrucibleConfig.HEAT_MULTIPLIER.get() : 1.0;
        if (mult == 1.0) return base;
        return mult <= 0 ? 0 : Math.max(1, (int) (base * mult));
    }

    public static Set<Block> allSources() {
        Set<Block> out = new LinkedHashSet<>();
        BuiltInRegistries.BLOCK.getDataMap(DATA_MAP).keySet().forEach(k -> out.add(BuiltInRegistries.BLOCK.get(k)));
        out.addAll(blockOverrides.keySet());
        for (TagOverride t : tagOverrides) {
            for (Holder<Block> h : BuiltInRegistries.BLOCK.getTagOrEmpty(t.tag())) out.add(h.value());
        }
        out.removeIf(b -> displayHeat(b) <= 0);
        return out;
    }

    private HeatSources() {}
}
