package dev.anomz.tieredcrucibles.block;

import dev.anomz.tieredcrucibles.CrucibleConfig;
import dev.anomz.tieredcrucibles.CrucibleTier;
import dev.anomz.tieredcrucibles.registry.ModRegistry;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.fluids.FluidUtil;

public class CrucibleBlock extends BaseEntityBlock {
    public static final MapCodec<CrucibleBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            CrucibleTier.CODEC.fieldOf("tier").forGetter(CrucibleBlock::tier),
            propertiesCodec()
    ).apply(i, CrucibleBlock::new));

    private static final VoxelShape INSIDE = box(2.0, 4.0, 2.0, 14.0, 16.0, 14.0);
    static final VoxelShape SHAPE = Shapes.join(Shapes.block(), INSIDE, BooleanOp.ONLY_FIRST);

    private final CrucibleTier tier;

    public CrucibleBlock(CrucibleTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public CrucibleTier tier() {
        return tier;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return INSIDE;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CrucibleBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModRegistry.CRUCIBLE_BE.get(), CrucibleBlockEntity::serverTick);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof CrucibleBlockEntity be)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        if (FluidUtil.getFluidHandler(stack).isPresent()) {
            if (!level.isClientSide()) {
                if (FluidUtil.interactWithFluidHandler(player, hand, be.fluidHandler())) be.syncNow();
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }

        if (!be.isMeltable(stack)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide()) {
            Component reason = be.rejectReason(stack);
            if (reason != null) {
                player.displayClientMessage(reason, true);
            } else {
                int max = player.isShiftKeyDown() && CrucibleConfig.SNEAK_INSERTS_STACK.get() ? stack.getCount() : 1;
                int inserted = be.insert(stack, max, false);
                if (inserted > 0) {
                    stack.consume(inserted, player);
                    be.syncNow();
                }
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof CrucibleBlockEntity be) {
            player.displayClientMessage(be.statusMessage(), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide() || !(level.getBlockEntity(pos) instanceof CrucibleBlockEntity be)) return;
        if (entity.getY() >= pos.getY() + 15.0 / 16.0 || entity.getBoundingBox().maxY <= pos.getY() + 0.25) return;

        if (entity instanceof ItemEntity item && item.isAlive() && CrucibleConfig.ACCEPT_DROPPED_ITEMS.get()) {
            ItemStack stack = item.getItem();
            int inserted = be.insert(stack, stack.getCount(), false);
            if (inserted > 0) {
                stack.shrink(inserted);
                if (stack.isEmpty()) item.discard();
                else item.setItem(stack);
                be.syncNow();
                if (!item.isAlive()) return;
            }
        }
        if (CrucibleConfig.HOT_FLUID_BURNS.get() && be.holdsHotFluid()) {
            entity.lavaHurt();
        }
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean moved) {
        super.neighborChanged(state, level, pos, neighborBlock, neighborPos, moved);
        if (neighborPos.equals(pos.below()) && level.getBlockEntity(pos) instanceof CrucibleBlockEntity be) {
            be.onNeighborChanged();
        }
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof CrucibleBlockEntity be ? be.comparatorSignal() : 0;
    }
}
