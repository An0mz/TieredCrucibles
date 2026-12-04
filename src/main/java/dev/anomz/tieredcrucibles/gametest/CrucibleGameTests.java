package dev.anomz.tieredcrucibles.gametest;

import dev.anomz.tieredcrucibles.CrucibleTier;
import dev.anomz.tieredcrucibles.TieredCrucibles;
import dev.anomz.tieredcrucibles.block.CrucibleBlockEntity;
import dev.anomz.tieredcrucibles.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(TieredCrucibles.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CrucibleGameTests {
    private static final BlockPos HEAT = new BlockPos(2, 1, 2);
    private static final BlockPos CRUCIBLE = new BlockPos(2, 2, 2);

    private static CrucibleBlockEntity place(GameTestHelper h, CrucibleTier tier, net.minecraft.world.level.block.Block heat) {
        h.setBlock(HEAT, heat);
        h.setBlock(CRUCIBLE, ModRegistry.CRUCIBLES.get(tier).get());
        return h.getBlockEntity(CRUCIBLE);
    }

    @GameTest(template = "empty", timeoutTicks = 700)
    public static void meltsCobblestoneIntoLava(GameTestHelper h) {
        CrucibleBlockEntity be = place(h, CrucibleTier.FIRED, Blocks.MAGMA_BLOCK);
        int inserted = be.insert(new ItemStack(Items.COBBLESTONE, 4), 4, false);
        h.assertTrue(inserted == 4, "expected 4 cobblestone inserted, got " + inserted);
        h.succeedWhen(() -> {
            h.assertTrue(be.fluid().is(Fluids.LAVA), "no lava yet");
            h.assertTrue(be.fluid().getAmount() == 1000, "lava " + be.fluid().getAmount() + " != 1000");
            h.assertTrue(be.solidAmount() == 0, "solid left: " + be.solidAmount());
        });
    }

    @GameTest(template = "empty", timeoutTicks = 120)
    public static void noHeatNoMelting(GameTestHelper h) {
        CrucibleBlockEntity be = place(h, CrucibleTier.FIRED, Blocks.STONE);
        be.insert(new ItemStack(Items.COBBLESTONE), 1, false);
        h.runAfterDelay(100, () -> {
            h.assertTrue(be.fluid().isEmpty(), "melted without heat");
            h.assertTrue(be.solidAmount() == 250, "solid changed");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void unlitCampfireGivesNoHeat(GameTestHelper h) {
        CrucibleBlockEntity be = place(h, CrucibleTier.FIRED, Blocks.CAMPFIRE);
        h.setBlock(HEAT, Blocks.CAMPFIRE.defaultBlockState().setValue(net.minecraft.world.level.block.CampfireBlock.LIT, false));
        be.insert(new ItemStack(Items.COBBLESTONE), 1, false);
        h.runAfterDelay(60, () -> {
            h.assertTrue(be.fluid().isEmpty(), "unlit campfire melted");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void tierGatesRecipes(GameTestHelper h) {
        CrucibleBlockEntity stone = place(h, CrucibleTier.FIRED, Blocks.STONE);
        h.assertTrue(stone.insert(new ItemStack(Items.NETHERRACK), 1, false) == 0, "stone crucible accepted netherrack");
        h.setBlock(CRUCIBLE, ModRegistry.CRUCIBLES.get(CrucibleTier.IRON).get());
        CrucibleBlockEntity iron = h.getBlockEntity(CRUCIBLE);
        h.assertTrue(iron.insert(new ItemStack(Items.NETHERRACK), 1, false) == 1, "iron crucible rejected netherrack");
        h.assertTrue(iron.insert(new ItemStack(Items.OBSIDIAN), 1, false) == 0, "iron crucible accepted obsidian");
        h.setBlock(CRUCIBLE, ModRegistry.CRUCIBLES.get(CrucibleTier.DIAMOND).get());
        CrucibleBlockEntity diamond = h.getBlockEntity(CRUCIBLE);
        h.assertTrue(diamond.insert(new ItemStack(Items.OBSIDIAN), 1, false) == 1, "diamond crucible rejected obsidian");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void capacityLimitsInsertion(GameTestHelper h) {
        CrucibleBlockEntity be = place(h, CrucibleTier.FIRED, Blocks.STONE);
        int inserted = be.insert(new ItemStack(Items.COBBLESTONE, 64), 64, false);
        h.assertTrue(inserted == 16, "stone crucible (4000 mB) should take 16 cobble, took " + inserted);
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void itemAndFluidCapabilities(GameTestHelper h) {
        CrucibleBlockEntity be = place(h, CrucibleTier.NETHERITE, Blocks.LAVA);
        BlockPos abs = h.absolutePos(CRUCIBLE);
        var items = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, abs, Direction.UP);
        h.assertTrue(items != null, "no item handler");
        ItemStack rest = items.insertItem(0, new ItemStack(Items.COBBLESTONE, 2), false);
        h.assertTrue(rest.isEmpty(), "hopper-style insert left " + rest.getCount());
        ItemStack dirt = items.insertItem(0, new ItemStack(Items.DIRT), false);
        h.assertTrue(dirt.getCount() == 1, "accepted dirt");

        var fluids = h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, abs, Direction.DOWN);
        h.assertTrue(fluids != null, "no fluid handler");
        h.assertTrue(fluids.fill(new net.neoforged.neoforge.fluids.FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE) == 0, "accepted fluid input");
        h.assertTrue(h.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, abs, null) == null, "energy exposed while disabled");

        h.succeedWhen(() -> {
            h.assertTrue(be.fluid().getAmount() == 500, "lava " + be.fluid().getAmount());
            var drained = fluids.drain(500, IFluidHandler.FluidAction.EXECUTE);
            h.assertTrue(drained.getAmount() == 500 && drained.is(Fluids.LAVA), "drain failed");
            h.assertTrue(be.fluid().isEmpty(), "not empty after drain");
        });
    }

    @GameTest(template = "empty")
    public static void configOverridesHeat(GameTestHelper h) {
        var cfg = dev.anomz.tieredcrucibles.CrucibleConfig.HEAT_OVERRIDES;
        var original = cfg.get();
        try {
            h.assertTrue(dev.anomz.tieredcrucibles.HeatSources.heatOf(Blocks.LAVA.defaultBlockState()) == 3, "default lava heat != 3");
            cfg.set(java.util.List.of("minecraft:lava=10", "#minecraft:campfires=0", "minecraft:stone=5", "bad entry=x"));
            dev.anomz.tieredcrucibles.HeatSources.reloadOverrides();
            h.assertTrue(dev.anomz.tieredcrucibles.HeatSources.heatOf(Blocks.LAVA.defaultBlockState()) == 10, "lava override not applied");
            h.assertTrue(dev.anomz.tieredcrucibles.HeatSources.heatOf(Blocks.CAMPFIRE.defaultBlockState()) == 0, "tag override not applied");
            h.assertTrue(dev.anomz.tieredcrucibles.HeatSources.heatOf(Blocks.STONE.defaultBlockState()) == 5, "new heat source not added");
            h.assertTrue(dev.anomz.tieredcrucibles.HeatSources.heatOf(Blocks.TORCH.defaultBlockState()) == 1, "unrelated source changed");
        } finally {
            cfg.set(original);
            dev.anomz.tieredcrucibles.HeatSources.reloadOverrides();
        }
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 2600)
    public static void lavaTakesUpSpace(GameTestHelper h) {
        CrucibleBlockEntity be = place(h, CrucibleTier.FIRED, Blocks.MAGMA_BLOCK);
        h.assertTrue(be.insert(new ItemStack(Items.COBBLESTONE, 64), 64, false) == 16, "should fill with 16 cobble");
        h.succeedWhen(() -> {
            h.assertTrue(be.fluid().getAmount() == 4000, "lava " + be.fluid().getAmount());
            h.assertTrue(be.insert(new ItemStack(Items.COBBLESTONE), 1, false) == 0, "full of lava but still took cobble");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void lavaBurnsEntities(GameTestHelper h) {
        CrucibleBlockEntity be = place(h, CrucibleTier.FIRED, Blocks.MAGMA_BLOCK);
        be.insert(new ItemStack(Items.COBBLESTONE), 1, false);
        h.runAfterDelay(20, () -> {
            h.assertTrue(be.fluid().getAmount() > 0, "no lava yet");
            var pig = h.spawn(net.minecraft.world.entity.EntityType.PIG, new net.minecraft.world.phys.Vec3(2.5, 2.3, 2.5));
            h.succeedWhen(() -> h.assertTrue(pig.isOnFire() && pig.getHealth() < pig.getMaxHealth(), "pig not burning"));
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void noBurnWithoutLava(GameTestHelper h) {
        place(h, CrucibleTier.FIRED, Blocks.STONE);
        var pig = h.spawn(net.minecraft.world.entity.EntityType.PIG, new net.minecraft.world.phys.Vec3(2.5, 2.3, 2.5));
        h.runAfterDelay(60, () -> {
            h.assertTrue(!pig.isOnFire() && pig.getHealth() == pig.getMaxHealth(), "pig hurt in empty crucible");
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void droppedItemsGetPulledIn(GameTestHelper h) {
        CrucibleBlockEntity be = place(h, CrucibleTier.FIRED, Blocks.STONE);
        h.spawnItem(Items.COBBLESTONE, 2.5f, 2.5f, 2.5f);
        h.succeedWhen(() -> h.assertTrue(be.solidAmount() == 250, "dropped cobble not inserted: " + be.solidAmount()));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void allthemodiumNeedsPower(GameTestHelper h) {
        if (!CrucibleTier.ALLTHEMODIUM.isAvailable()) {
            h.succeed();
            return;
        }
        CrucibleBlockEntity be = place(h, CrucibleTier.ALLTHEMODIUM, Blocks.MAGMA_BLOCK);
        be.insert(new ItemStack(Items.COBBLESTONE, 4), 4, false);
        var energy = h.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, h.absolutePos(CRUCIBLE), Direction.NORTH);
        h.assertTrue(energy != null, "no energy capability on a powered tier");
        h.runAfterDelay(40, () -> {
            h.assertTrue(be.fluid().isEmpty(), "melted without power");
            energy.receiveEnergy(100_000, false);
            h.succeedWhen(() -> h.assertTrue(be.fluid().getAmount() == 1000, "lava " + be.fluid().getAmount()));
        });
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void energyOnlyCrucible(GameTestHelper h) {
        var cfg = CrucibleTier.GOLD.config();
        int oldCost = cfg.energyPerTick().get(), oldHeat = cfg.energyHeat().get();
        Runnable restore = () -> {
            cfg.energyPerTick().set(oldCost);
            cfg.energyHeat().set(oldHeat);
        };
        cfg.energyPerTick().set(50);
        cfg.energyHeat().set(5);
        CrucibleBlockEntity be = place(h, CrucibleTier.GOLD, Blocks.STONE);
        be.insert(new ItemStack(Items.COBBLESTONE, 4), 4, false);
        h.runAfterDelay(40, () -> {
            if (!be.fluid().isEmpty()) {
                restore.run();
                h.fail("melted with no heat and no power");
            }
            var energy = h.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, h.absolutePos(CRUCIBLE), null);
            energy.receiveEnergy(100_000, false);
            h.runAfterDelay(100, () -> {
                restore.run();
                h.assertTrue(be.fluid().getAmount() == 1000, "energy-only crucible made " + be.fluid().getAmount() + " mB");
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty")
    public static void disabledTierIsSkipped(GameTestHelper h) {
        var goldEnabled = dev.anomz.tieredcrucibles.CommonConfig.ENABLED.get(CrucibleTier.GOLD);
        boolean original = goldEnabled.get();
        goldEnabled.set(true);
        var below = new dev.anomz.tieredcrucibles.recipe.CrucibleBelowIngredient(CrucibleTier.DIAMOND);
        var condition = new dev.anomz.tieredcrucibles.recipe.TierEnabledCondition(CrucibleTier.GOLD);
        try {
            h.assertTrue(below.item() == ModRegistry.CRUCIBLE_ITEMS.get(CrucibleTier.GOLD).get(), "diamond should need gold");
            h.assertTrue(condition.test(null), "gold condition should pass when enabled");
            goldEnabled.set(false);
            h.assertTrue(below.item() == ModRegistry.CRUCIBLE_ITEMS.get(CrucibleTier.IRON).get(), "diamond should fall back to iron");
            h.assertTrue(!condition.test(null), "gold recipe condition still passes");
            h.assertTrue(new dev.anomz.tieredcrucibles.recipe.CrucibleBelowIngredient(CrucibleTier.FIRED).item() == ModRegistry.UNFIRED_CRUCIBLE_ITEM.get(), "lowest tier should fall back to unfired");
        } finally {
            goldEnabled.set(original);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void loadedRecipesFollowConfig(GameTestHelper h) {
        var recipes = h.getLevel().getRecipeManager();
        boolean goldRecipe = recipes.byKey(TieredCrucibles.id("gold_crucible")).isPresent();
        h.assertTrue(goldRecipe == CrucibleTier.GOLD.isEnabled(), "gold recipe loaded=" + goldRecipe + " but enabled=" + CrucibleTier.GOLD.isEnabled());
        var diamond = recipes.byKey(TieredCrucibles.id("diamond_crucible")).orElseThrow().value();
        var expected = new ItemStack(CrucibleTier.GOLD.isEnabled() ? ModRegistry.CRUCIBLE_ITEMS.get(CrucibleTier.GOLD).get() : ModRegistry.CRUCIBLE_ITEMS.get(CrucibleTier.IRON).get());
        h.assertTrue(diamond.getIngredients().stream().anyMatch(i -> i.test(expected)), "diamond recipe does not take " + expected);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void customTiersWork(GameTestHelper h) {
        var recipes = h.getLevel().getRecipeManager();
        for (CrucibleTier tier : CrucibleTier.all()) {
            if (!tier.custom || !tier.isAvailable()) continue;
            h.assertTrue(ModRegistry.CRUCIBLES.containsKey(tier), tier + " block not registered");
            h.setBlock(CRUCIBLE, ModRegistry.CRUCIBLES.get(tier).get());
            CrucibleBlockEntity be = h.getBlockEntity(CRUCIBLE);
            h.assertTrue(be.tier() == tier && be.insert(new ItemStack(Items.COBBLESTONE), 1, false) == 1, tier + " crucible does not accept cobblestone");
            var lootKey = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, TieredCrucibles.id("blocks/" + tier + "_crucible"));
            h.assertTrue(h.getLevel().getServer().reloadableRegistries().get().registryOrThrow(net.minecraft.core.registries.Registries.LOOT_TABLE).containsKey(lootKey), tier + " has no loot table");
            int next = tier.order() + 1;
            if (next < CrucibleTier.all().size()) {
                CrucibleTier above = CrucibleTier.all().get(next);
                var aboveRecipe = recipes.byKey(TieredCrucibles.id(above + "_crucible"));
                if (aboveRecipe.isPresent()) {
                    var stack = new ItemStack(ModRegistry.CRUCIBLE_ITEMS.get(tier).get());
                    var recipe = aboveRecipe.get().value();
                    boolean uses = recipe instanceof net.minecraft.world.item.crafting.SmithingRecipe smithing
                            ? smithing.isBaseIngredient(stack)
                            : recipe.getIngredients().stream().anyMatch(i -> i.test(stack));
                    h.assertTrue(uses, above + " recipe does not use the " + tier + " crucible");
                }
            }
        }
        h.succeed();
    }
}
