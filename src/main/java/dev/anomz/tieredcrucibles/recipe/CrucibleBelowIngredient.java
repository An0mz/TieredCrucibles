package dev.anomz.tieredcrucibles.recipe;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.anomz.tieredcrucibles.CrucibleTier;
import dev.anomz.tieredcrucibles.registry.ModRegistry;
import java.util.stream.Stream;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.crafting.ICustomIngredient;
import net.neoforged.neoforge.common.crafting.IngredientType;

/** The closest enabled crucible below {@code tier}, or the Unfired Crucible when none is. */
public record CrucibleBelowIngredient(CrucibleTier tier) implements ICustomIngredient {
    public static final MapCodec<CrucibleBelowIngredient> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            CrucibleTier.CODEC.fieldOf("tier").forGetter(CrucibleBelowIngredient::tier)
    ).apply(i, CrucibleBelowIngredient::new));
    public static final StreamCodec<io.netty.buffer.ByteBuf, CrucibleBelowIngredient> STREAM_CODEC =
            CrucibleTier.STREAM_CODEC.map(CrucibleBelowIngredient::new, CrucibleBelowIngredient::tier);

    public Item item() {
        var tiers = CrucibleTier.all();
        for (int i = tier.order() - 1; i >= 0; i--) {
            if (tiers.get(i).isEnabled() && ModRegistry.CRUCIBLE_ITEMS.containsKey(tiers.get(i))) {
                return ModRegistry.CRUCIBLE_ITEMS.get(tiers.get(i)).get();
            }
        }
        return ModRegistry.UNFIRED_CRUCIBLE_ITEM.get();
    }

    @Override
    public boolean test(ItemStack stack) {
        return stack.is(item());
    }

    @Override
    public Stream<ItemStack> getItems() {
        return Stream.of(new ItemStack(item()));
    }

    @Override
    public boolean isSimple() {
        return true;
    }

    @Override
    public IngredientType<?> getType() {
        return ModRegistry.CRUCIBLE_BELOW.get();
    }
}
