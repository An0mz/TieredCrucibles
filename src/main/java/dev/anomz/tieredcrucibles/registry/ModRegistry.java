package dev.anomz.tieredcrucibles.registry;

import dev.anomz.tieredcrucibles.CrucibleTier;
import dev.anomz.tieredcrucibles.TieredCrucibles;
import dev.anomz.tieredcrucibles.block.CrucibleBlock;
import dev.anomz.tieredcrucibles.block.CrucibleBlockEntity;
import dev.anomz.tieredcrucibles.block.CrucibleBlockItem;
import dev.anomz.tieredcrucibles.block.UnfiredCrucibleBlock;
import dev.anomz.tieredcrucibles.recipe.MeltingRecipe;
import java.util.EnumMap;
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
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, TieredCrucibles.MOD_ID);

    public static final Map<CrucibleTier, DeferredBlock<CrucibleBlock>> CRUCIBLES = new EnumMap<>(CrucibleTier.class);
    public static final Map<CrucibleTier, DeferredItem<CrucibleBlockItem>> CRUCIBLE_ITEMS = new EnumMap<>(CrucibleTier.class);

    static {
        for (CrucibleTier tier : CrucibleTier.values()) {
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

    public static final Supplier<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.tieredcrucibles"))
            .icon(() -> CRUCIBLE_ITEMS.get(CrucibleTier.FIRED).toStack())
            .displayItems((params, out) -> {
                out.accept(UNFIRED_CRUCIBLE_ITEM.get());
                CRUCIBLE_ITEMS.values().forEach(i -> out.accept(i.get()));
            })
            .build());

    private static BlockBehaviour.Properties properties(CrucibleTier tier) {
        BlockBehaviour.Properties p = BlockBehaviour.Properties.of().requiresCorrectToolForDrops().noOcclusion();
        return switch (tier) {
            case FIRED -> p.mapColor(MapColor.TERRACOTTA_ORANGE).strength(1.5f, 6.0f).sound(SoundType.STONE);
            case COPPER -> p.mapColor(MapColor.COLOR_ORANGE).strength(3.0f, 6.0f).sound(SoundType.COPPER);
            case IRON -> p.mapColor(MapColor.METAL).strength(5.0f, 6.0f).sound(SoundType.METAL);
            case GOLD -> p.mapColor(MapColor.GOLD).strength(3.0f, 6.0f).sound(SoundType.METAL);
            case DIAMOND -> p.mapColor(MapColor.DIAMOND).strength(5.0f, 6.0f).sound(SoundType.METAL);
            case NETHERITE -> p.mapColor(MapColor.COLOR_BLACK).strength(30.0f, 1200.0f).sound(SoundType.NETHERITE_BLOCK);
            case ALLTHEMODIUM -> p.mapColor(MapColor.COLOR_YELLOW).strength(50.0f, 3600.0f).sound(SoundType.NETHERITE_BLOCK);
        };
    }

    private static Item.Properties itemProperties(CrucibleTier tier) {
        Item.Properties p = new Item.Properties();
        return tier.atLeast(CrucibleTier.NETHERITE) ? p.fireResistant() : p;
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        RECIPE_TYPES.register(bus);
        RECIPE_SERIALIZERS.register(bus);
        TABS.register(bus);
    }

    private ModRegistry() {}
}
