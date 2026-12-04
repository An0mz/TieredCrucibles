package dev.anomz.tieredcrucibles.compat.jei;

import dev.anomz.tieredcrucibles.CrucibleTier;
import dev.anomz.tieredcrucibles.HeatSources;
import dev.anomz.tieredcrucibles.TieredCrucibles;
import dev.anomz.tieredcrucibles.recipe.MeltingRecipe;
import dev.anomz.tieredcrucibles.registry.ModRegistry;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.runtime.IJeiRuntime;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.Fluid;

@JeiPlugin
public class JeiCompat implements IModPlugin {
    public static final RecipeType<RecipeHolder<MeltingRecipe>> MELTING =
            RecipeType.createRecipeHolderType(TieredCrucibles.id("melting"));
    public static final RecipeType<HeatEntry> HEAT = RecipeType.create(TieredCrucibles.MOD_ID, "heat", HeatEntry.class);

    public record HeatEntry(Block block, int heat) {}

    @Override
    public ResourceLocation getPluginUid() {
        return TieredCrucibles.id("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration reg) {
        IGuiHelper gui = reg.getJeiHelpers().getGuiHelper();
        reg.addRecipeCategories(new MeltingCategory(gui), new HeatCategory(gui));
    }

    @Override
    public void registerRecipes(IRecipeRegistration reg) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        reg.addRecipes(MELTING, level.getRecipeManager().getAllRecipesFor(ModRegistry.MELTING_TYPE.get()));

        List<HeatEntry> heat = new ArrayList<>();
        java.util.Set<net.minecraft.world.item.Item> seen = new java.util.HashSet<>();
        for (Block block : HeatSources.allSources()) {
            boolean liquid = block instanceof LiquidBlock;
            if (!liquid && (block.asItem() == Items.AIR || !seen.add(block.asItem()))) continue;
            heat.add(new HeatEntry(block, HeatSources.displayHeat(block)));
        }
        heat.sort(Comparator.comparingInt(HeatEntry::heat));
        reg.addRecipes(HEAT, heat);
        com.mojang.logging.LogUtils.getLogger().info("[tieredcrucibles] JEI: {} heat sources", heat.size());
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration reg) {
        ModRegistry.CRUCIBLE_ITEMS.forEach((tier, item) -> {
            if (tier.isEnabled()) reg.addRecipeCatalyst(item.get(), MELTING, HEAT);
        });
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        List<ItemStack> hidden = new ArrayList<>();
        ModRegistry.CRUCIBLE_ITEMS.forEach((tier, item) -> {
            if (!tier.isEnabled()) hidden.add(item.toStack());
        });
        if (!hidden.isEmpty()) runtime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, hidden);
    }

    private static final class MeltingCategory implements IRecipeCategory<RecipeHolder<MeltingRecipe>> {
        private final IDrawable icon;
        private final IDrawable arrow;

        MeltingCategory(IGuiHelper gui) {
            this.icon = gui.createDrawableItemStack(ModRegistry.CRUCIBLE_ITEMS.get(CrucibleTier.FIRED).toStack());
            this.arrow = gui.getRecipeArrow();
        }

        @Override public RecipeType<RecipeHolder<MeltingRecipe>> getRecipeType() { return MELTING; }
        @Override public Component getTitle() { return Component.translatable("jei.tieredcrucibles.melting"); }
        @Override public IDrawable getIcon() { return icon; }
        @Override public int getWidth() { return 120; }
        @Override public int getHeight() { return 40; }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<MeltingRecipe> holder, IFocusGroup focuses) {
            MeltingRecipe r = holder.value();
            builder.addSlot(RecipeIngredientRole.INPUT, 10, 4).setStandardSlotBackground().addIngredients(r.ingredient());
            builder.addSlot(RecipeIngredientRole.OUTPUT, 70, 4).setStandardSlotBackground()
                    .addFluidStack(r.result().getFluid(), r.result().getAmount())
                    .addRichTooltipCallback((view, tooltip) -> tooltip.add(Component.literal(r.result().getAmount() + " mB").withStyle(ChatFormatting.GRAY)));
            var catalysts = builder.addInvisibleIngredients(RecipeIngredientRole.CATALYST);
            ModRegistry.CRUCIBLE_ITEMS.forEach((tier, item) -> {
                if (tier.isEnabled() && tier.atLeast(r.minTier())) catalysts.addItemStack(item.toStack());
            });
        }

        @Override
        public void draw(RecipeHolder<MeltingRecipe> holder, IRecipeSlotsView view, GuiGraphics g, double mx, double my) {
            MeltingRecipe r = holder.value();
            arrow.draw(g, 36, 4);
            var font = Minecraft.getInstance().font;
            g.drawString(font, r.result().getAmount() + " mB", 92, 8, 0xFF404040, false);
            Component line = Component.translatable("jei.tieredcrucibles.min_tier", r.minTier().displayName());
            if (r.minHeat() > 0) line = line.copy().append(", ").append(Component.translatable("jei.tieredcrucibles.min_heat", r.minHeat()));
            g.drawString(font, line, 2, 28, 0xFF404040, false);
        }
    }

    private static final class HeatCategory implements IRecipeCategory<HeatEntry> {
        private final IDrawable icon;

        HeatCategory(IGuiHelper gui) {
            this.icon = gui.createDrawableItemStack(new ItemStack(Items.CAMPFIRE));
        }

        @Override public RecipeType<HeatEntry> getRecipeType() { return HEAT; }
        @Override public Component getTitle() { return Component.translatable("jei.tieredcrucibles.heat"); }
        @Override public IDrawable getIcon() { return icon; }
        @Override public int getWidth() { return 120; }
        @Override public int getHeight() { return 22; }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, HeatEntry entry, IFocusGroup focuses) {
            var slot = builder.addSlot(RecipeIngredientRole.INPUT, 3, 3).setStandardSlotBackground();
            if (entry.block() instanceof LiquidBlock liquid) {
                Fluid fluid = liquid.fluid;
                slot.addFluidStack(fluid, 1000);
            } else {
                slot.addIngredient(VanillaTypes.ITEM_STACK, new ItemStack(entry.block()));
            }
        }

        @Override
        public void draw(HeatEntry entry, IRecipeSlotsView view, GuiGraphics g, double mx, double my) {
            Component text = Component.translatable("jei.tieredcrucibles.heat_value", entry.heat());
            if (entry.block().defaultBlockState().hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT)) {
                text = text.copy().append(" ").append(Component.translatable("jei.tieredcrucibles.while_lit"));
            }
            g.drawString(Minecraft.getInstance().font, text, 26, 7, 0xFF404040, false);
        }
    }
}
