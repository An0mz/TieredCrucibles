package dev.anomz.tieredcrucibles.recipe;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.anomz.tieredcrucibles.CrucibleTier;
import net.neoforged.neoforge.common.conditions.ICondition;

public record TierEnabledCondition(CrucibleTier tier) implements ICondition {
    public static final MapCodec<TierEnabledCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            CrucibleTier.CODEC.fieldOf("tier").forGetter(TierEnabledCondition::tier)
    ).apply(i, TierEnabledCondition::new));

    @Override
    public boolean test(IContext context) {
        return tier.isEnabled();
    }

    @Override
    public MapCodec<? extends ICondition> codec() {
        return CODEC;
    }
}
