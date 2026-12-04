package dev.anomz.tieredcrucibles.registry;

import dev.anomz.tieredcrucibles.CrucibleTier;
import dev.anomz.tieredcrucibles.TieredCrucibles;
import dev.anomz.tieredcrucibles.block.CrucibleBlock;
import dev.anomz.tieredcrucibles.block.CrucibleBlockEntity;
import dev.anomz.tieredcrucibles.block.CrucibleBlockItem;
import dev.anomz.tieredcrucibles.block.UnfiredCrucibleBlock;
import com.mojang.serialization.MapCodec;
import dev.anomz.tieredcrucibles.recipe.CrucibleBelowIngredient;
import dev.anomz.tieredcrucibles.recipe.MeltingRecipe;
import dev.anomz.tieredcrucibles.recipe.TierEnabledCondition;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.common.crafting.IngredientType;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModRegistry {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TieredCrucibles.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TieredCrucibles.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, TieredCrucibles.MOD_ID);
    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, TieredCrucibles.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, TieredCrucibles.MOD_ID);
    private static final DeferredRegister<IngredientType<?>> INGREDIENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.INGREDIENT_TYPES, TieredCrucibles.MOD_ID);
    private static final DeferredRegister<MapCodec<? extends ICondition>> CONDITIONS =
            DeferredRegister.create(NeoForgeRegistries.Keys.CONDITION_CODECS, TieredCrucibles.MOD_ID);
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, TieredCrucibles.MOD_ID);

    public static final Map<CrucibleTier, DeferredBlock<CrucibleBlock>> CRUCIBLES = new LinkedHashMap<>();
    public static final Map<CrucibleTier, DeferredItem<CrucibleBlockItem>> CRUCIBLE_ITEMS = new LinkedHashMap<>();

    static {
        for (CrucibleTier tier : CrucibleTier.all()) {
            if (!tier.isAvailable()) continue;
            String name = tier.getSerializedName() + "_crucible";
            DeferredBlock<CrucibleBlock> block = BLOCKS.register(name, () -> new CrucibleBlock(tier, properties(tier)));
            CRUCIBLES.put(tier, block);
            CRUCIBLE_ITEMS.put(tier, ITEMS.register(name, () -> new CrucibleBlockItem(block.get(), tier, itemProperties(tier))));
        }
    }

    public static final DeferredBlock<UnfiredCrucibleBlock> UNFIRED_CRUCIBLE = BLOCKS.register("unfired_crucible",
            () -> new UnfiredCrucibleBlock(BlockBehaviour.Properties.of().mapColor(MapColor.CLAY).strength(0.6f).sound(SoundType.GRAVEL).noOcclusion()));
    public static final DeferredItem<net.minecraft.world.item.BlockItem> UNFIRED_CRUCIBLE_ITEM = ITEMS.registerSimpleBlockItem(UNFIRED_CRUCIBLE);

    @SuppressWarnings("DataFlowIssue")
    public static final Supplier<BlockEntityType<CrucibleBlockEntity>> CRUCIBLE_BE = BLOCK_ENTITIES.register("crucible",
            () -> BlockEntityType.Builder.of(CrucibleBlockEntity::new,
                    CRUCIBLES.values().stream().map(DeferredBlock::get).toArray(CrucibleBlock[]::new)).build(null));

    public static final DeferredHolder<RecipeType<?>, RecipeType<MeltingRecipe>> MELTING_TYPE = RECIPE_TYPES.register("melting",
            () -> RecipeType.simple(TieredCrucibles.id("melting")));
    public static final DeferredHolder<RecipeSerializer<?>, MeltingRecipe.Serializer> MELTING_SERIALIZER =
            RECIPE_SERIALIZERS.register("melting", MeltingRecipe.Serializer::new);

    public static final Supplier<IngredientType<CrucibleBelowIngredient>> CRUCIBLE_BELOW = INGREDIENT_TYPES.register("crucible_below",
            () -> new IngredientType<>(CrucibleBelowIngredient.CODEC, CrucibleBelowIngredient.STREAM_CODEC));
    public static final Supplier<MapCodec<TierEnabledCondition>> TIER_ENABLED = CONDITIONS.register("tier_enabled", () -> TierEnabledCondition.CODEC);

    public static final Supplier<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.tieredcrucibles"))
            .icon(() -> CRUCIBLE_ITEMS.get(CrucibleTier.FIRED).toStack())
            .displayItems((params, out) -> {
                out.accept(UNFIRED_CRUCIBLE_ITEM.get());
                CRUCIBLE_ITEMS.forEach((tier, item) -> {
                    if (tier.isEnabled()) out.accept(item.get());
                });
            })
            .build());

    private static BlockBehaviour.Properties properties(CrucibleTier tier) {
        return BlockBehaviour.Properties.of().requiresCorrectToolForDrops().noOcclusion()
                .mapColor(tier.mapColor).strength(tier.strength, tier.resistance).sound(tier.sound);
    }

    private static Item.Properties itemProperties(CrucibleTier tier) {
        Item.Properties p = new Item.Properties();
        return tier.fireResistant ? p.fireResistant() : p;
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        RECIPE_TYPES.register(bus);
        RECIPE_SERIALIZERS.register(bus);
        TABS.register(bus);
        INGREDIENT_TYPES.register(bus);
        CONDITIONS.register(bus);
    }

    private ModRegistry() {}
}
