package dev.anomz.tieredcrucibles.block;

import dev.anomz.tieredcrucibles.CrucibleConfig;
import dev.anomz.tieredcrucibles.CrucibleTier;
import dev.anomz.tieredcrucibles.HeatSources;
import dev.anomz.tieredcrucibles.recipe.MeltingRecipe;
import dev.anomz.tieredcrucibles.registry.ModRegistry;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;

public class CrucibleBlockEntity extends BlockEntity {
    private static final int HEAT_RECHECK_TICKS = 20;
    private static final int SYNC_INTERVAL = 10;

    private final CrucibleTier tier;
    private final FluidTank tank;
    private final OutputFluidHandler fluidHandler = new OutputFluidHandler();
    private final InputItemHandler itemHandler = new InputItemHandler();
    private final CrucibleEnergy energy = new CrucibleEnergy();

    private int solidAmount;
    private FluidStack solidFluid = FluidStack.EMPTY;
    private int solidMinHeat;
    private ItemStack solidItem = ItemStack.EMPTY;

    private double meltProgress;
    private int heat;
    private int heatCooldown;
    private boolean needsSync;
    private long lastSyncTick;
    private int clientCapacity = 1000;

    @Nullable
    private RecipeHolder<MeltingRecipe> lastRecipe;

    public CrucibleBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.CRUCIBLE_BE.get(), pos, state);
        this.tier = state.getBlock() instanceof CrucibleBlock cb ? cb.tier() : CrucibleTier.FIRED;
        this.tank = new FluidTank(tier.defaultCapacityForInit()) {
            @Override
            protected void onContentsChanged() {
                markForSync();
            }
        };
    }

    public CrucibleTier tier() {
        return tier;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CrucibleBlockEntity be) {
        be.tickServer(level);
    }

    private void tickServer(Level level) {
        if (needsSync && level.getGameTime() - lastSyncTick >= SYNC_INTERVAL) sync();
        if (solidAmount <= 0) return;

        if (--heatCooldown <= 0) {
            heat = HeatSources.heatAt(level, worldPosition.below());
            heatCooldown = HEAT_RECHECK_TICKS;
        }
        CrucibleConfig.TierValues cfg = tier.config();
        int energyCost = cfg.energyPerTick().get();
        if (energyCost > 0 && energy.getEnergyStored() < energyCost) return;
        int effectiveHeat = heat + poweredHeat();
        if (effectiveHeat <= 0 || effectiveHeat < cfg.minHeat().get() || effectiveHeat < solidMinHeat) return;

        int capacity = capacity();
        tank.setCapacity(capacity);
        int space = capacity - tank.getFluidAmount();
        if (space <= 0) return;

        if (energyCost > 0) energy.consume(energyCost);
        meltProgress += effectiveHeat * CrucibleConfig.BASE_MELT_RATE.get() * cfg.speed().get();
        int melt = (int) meltProgress;
        if (melt <= 0) {
            setChanged();
            return;
        }
        meltProgress -= melt;
        melt = Math.min(melt, Math.min(solidAmount, space));

        if (tank.isEmpty()) {
            tank.setFluid(solidFluid.copyWithAmount(melt));
        } else {
            tank.getFluid().grow(melt);
        }
        solidAmount -= melt;
        if (solidAmount <= 0) clearSolid();
        markForSync();
    }

    private void clearSolid() {
        solidAmount = 0;
        solidFluid = FluidStack.EMPTY;
        solidItem = ItemStack.EMPTY;
        solidMinHeat = 0;
        meltProgress = 0;
    }

    void onNeighborChanged() {
        heatCooldown = 0;
    }

    public int capacity() {
        if (level != null && level.isClientSide()) return clientCapacity;
        return CrucibleConfig.SPEC.isLoaded() ? tier.config().capacity().get() : tier.defaultCapacityForInit();
    }

    @Nullable
    private MeltingRecipe findRecipe(ItemStack stack) {
        if (level == null || stack.isEmpty()) return null;
        var found = level.getRecipeManager().getRecipeFor(ModRegistry.MELTING_TYPE.get(), new SingleRecipeInput(stack), level, lastRecipe);
        if (found.isEmpty()) return null;
        lastRecipe = found.get();
        return lastRecipe.value();
    }

    public boolean isMeltable(ItemStack stack) {
        return findRecipe(stack) != null;
    }

    @Nullable
    public Component rejectReason(ItemStack stack) {
        MeltingRecipe recipe = findRecipe(stack);
        if (recipe == null) return Component.translatable("message.tieredcrucibles.not_meltable");
        return rejectReason(recipe);
    }

    @Nullable
    private Component rejectReason(MeltingRecipe recipe) {
        if (!tier.atLeast(recipe.minTier()))
            return Component.translatable("message.tieredcrucibles.needs_tier", recipe.minTier().displayName());
        FluidStack current = !tank.isEmpty() ? tank.getFluid() : solidFluid;
        if (!current.isEmpty() && !FluidStack.isSameFluidSameComponents(current, recipe.result()))
            return Component.translatable("message.tieredcrucibles.wrong_fluid", current.getHoverName());
        if (freeSpace() < recipe.result().getAmount())
            return Component.translatable("message.tieredcrucibles.full");
        return null;
    }

    private int freeSpace() {
        return capacity() - solidAmount - tank.getFluidAmount();
    }

    public int insert(ItemStack stack, int max, boolean simulate) {
        MeltingRecipe recipe = findRecipe(stack);
        if (recipe == null || rejectReason(recipe) != null) return 0;
        int per = recipe.result().getAmount();
        int fits = per <= 0 ? max : freeSpace() / per;
        int count = Math.min(Math.min(max, stack.getCount()), fits);
        if (count <= 0 || simulate) return Math.max(count, 0);

        if (solidAmount <= 0) {
            solidFluid = recipe.result().copyWithAmount(1);
            solidMinHeat = 0;
        }
        solidAmount += per * count;
        solidMinHeat = Math.max(solidMinHeat, recipe.minHeat());
        solidItem = stack.copyWithCount(1);
        heatCooldown = 0;
        markForSync();
        return count;
    }

    public Component statusMessage() {
        heat = currentHeat();
        Component fluid = tank.isEmpty() ? Component.translatable("message.tieredcrucibles.empty") : tank.getFluid().getHoverName();
        var msg = Component.translatable("message.tieredcrucibles.status",
                fluid, tank.getFluidAmount(), capacity(), solidAmount, heat);
        CrucibleConfig.TierValues cfg = tier.config();
        if (cfg.usesEnergy()) {
            msg.append(Component.translatable("message.tieredcrucibles.status_energy",
                    energy.getEnergyStored(), energy.getMaxEnergyStored(), cfg.energyPerTick().get()));
        }
        if (heat < cfg.minHeat().get()) {
            msg.append(Component.translatable("message.tieredcrucibles.status_min_heat", cfg.minHeat().get()));
        }
        return msg;
    }

    public int currentHeat() {
        return (level == null ? 0 : HeatSources.heatAt(level, worldPosition.below())) + poweredHeat();
    }

    private int poweredHeat() {
        CrucibleConfig.TierValues cfg = tier.config();
        int cost = cfg.energyPerTick().get();
        return cost > 0 && energy.getEnergyStored() >= cost ? cfg.energyHeat().get() : 0;
    }

    public double meltRate(int heat) {
        CrucibleConfig.TierValues cfg = tier.config();
        if (heat <= 0 || heat < cfg.minHeat().get() || heat < solidMinHeat) return 0;
        return heat * CrucibleConfig.BASE_MELT_RATE.get() * cfg.speed().get();
    }

    public boolean holdsHotFluid() {
        FluidStack f = tank.getFluid();
        return !f.isEmpty() && f.getFluidType().getTemperature(f) >= CrucibleConfig.BURN_TEMPERATURE.get();
    }

    public int energyStored() {
        return energy.getEnergyStored();
    }

    public float renderSolid = -1f, renderFluid = -1f;

    public int comparatorSignal() {
        int cap = capacity();
        if (tank.isEmpty() || cap <= 0) return 0;
        return 1 + (int) ((tank.getFluidAmount() / (float) cap) * 14.0f);
    }

    public FluidStack fluid() {
        return tank.getFluid();
    }

    public int solidAmount() {
        return solidAmount;
    }

    public ItemStack solidItem() {
        return solidItem;
    }

    public IFluidHandler fluidHandler() {
        return fluidHandler;
    }

    public IItemHandler itemHandler() {
        return itemHandler;
    }

    @Nullable
    public static IEnergyStorage energyHandler(CrucibleBlockEntity be, @Nullable Direction side) {
        return CrucibleConfig.SPEC.isLoaded() && be.tier.config().usesEnergy() ? be.energy : null;
    }

    private final class OutputFluidHandler implements IFluidHandler {
        @Override public int getTanks() { return 1; }
        @Override public FluidStack getFluidInTank(int t) { return tank.getFluid(); }
        @Override public int getTankCapacity(int t) { return capacity(); }
        @Override public boolean isFluidValid(int t, FluidStack stack) { return false; }
        @Override public int fill(FluidStack resource, FluidAction action) { return 0; }
        @Override public FluidStack drain(FluidStack resource, FluidAction action) { return tank.drain(resource, action); }
        @Override public FluidStack drain(int maxDrain, FluidAction action) { return tank.drain(maxDrain, action); }
    }

    private final class InputItemHandler implements IItemHandler {
        @Override public int getSlots() { return 1; }
        @Override public ItemStack getStackInSlot(int slot) { return ItemStack.EMPTY; }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return ItemStack.EMPTY; }
        @Override public int getSlotLimit(int slot) { return 64; }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return findRecipe(stack) != null; }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (stack.isEmpty() || level == null || level.isClientSide()) return stack;
            int inserted = insert(stack, stack.getCount(), simulate);
            return inserted <= 0 ? stack : stack.copyWithCount(stack.getCount() - inserted);
        }
    }

    private final class CrucibleEnergy extends EnergyStorage {
        CrucibleEnergy() {
            super(100_000);
        }

        private void refreshCapacity() {
            if (CrucibleConfig.SPEC.isLoaded()) {
                capacity = tier.config().energyCapacity().get();
                maxReceive = capacity;
                if (energy > capacity) energy = capacity;
            }
        }

        @Override
        public int receiveEnergy(int toReceive, boolean simulate) {
            refreshCapacity();
            int received = super.receiveEnergy(toReceive, simulate);
            if (received > 0 && !simulate) setChanged();
            return received;
        }

        @Override
        public int getMaxEnergyStored() {
            refreshCapacity();
            return capacity;
        }

        @Override
        public boolean canExtract() {
            return false;
        }

        void consume(int amount) {
            energy = Math.max(0, energy - amount);
        }

        void set(int value) {
            energy = Math.max(0, value);
        }
    }

    private void markForSync() {
        setChanged();
        needsSync = true;
    }

    public void syncNow() {
        markForSync();
        sync();
    }

    private void sync() {
        if (level == null || level.isClientSide()) return;
        needsSync = false;
        lastSyncTick = level.getGameTime();
        BlockState state = getBlockState();
        level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        level.updateNeighbourForOutputSignal(worldPosition, state.getBlock());
    }

    private void writeShared(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put("Tank", tank.writeToNBT(registries, new CompoundTag()));
        tag.putInt("Solid", solidAmount);
        if (!solidFluid.isEmpty()) tag.put("SolidFluid", solidFluid.save(registries));
        if (!solidItem.isEmpty()) tag.put("SolidItem", solidItem.save(registries));
    }

    private void readShared(CompoundTag tag, HolderLookup.Provider registries) {
        tank.readFromNBT(registries, tag.getCompound("Tank"));
        solidAmount = tag.getInt("Solid");
        solidFluid = FluidStack.parseOptional(registries, tag.getCompound("SolidFluid"));
        solidItem = ItemStack.parseOptional(registries, tag.getCompound("SolidItem"));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        writeShared(tag, registries);
        tag.putInt("MinHeat", solidMinHeat);
        tag.putDouble("Progress", meltProgress);
        tag.putInt("Energy", energy.getEnergyStored());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        // Tank capacity must be large enough before reading so contents aren't truncated.
        tank.setCapacity(Integer.MAX_VALUE);
        readShared(tag, registries);
        solidMinHeat = tag.getInt("MinHeat");
        meltProgress = tag.getDouble("Progress");
        energy.set(tag.getInt("Energy"));
        if (tag.contains("Cap")) clientCapacity = tag.getInt("Cap");
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide()) tank.setCapacity(capacity());
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        writeShared(tag, registries);
        tag.putInt("Cap", capacity());
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
