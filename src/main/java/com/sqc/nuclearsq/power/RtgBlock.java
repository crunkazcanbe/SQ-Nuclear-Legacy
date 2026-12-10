package com.sqc.nuclearsq.power;

import com.sqc.nuclearsq.registry.PowerRegistry;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumActionResult;
import com.sqc.nuclearsq.compat.block.ItemInteractionResult;
import net.minecraft.entity.player.EntityPlayer;
import com.sqc.nuclearsq.compat.block.BlockPlaceContext;
import net.minecraft.world.World;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import com.sqc.nuclearsq.compat.block.EntityBlock;
import net.minecraft.tileentity.TileEntity;
import com.sqc.nuclearsq.compat.block.BlockEntityTicker;
import com.sqc.nuclearsq.compat.block.BlockEntityType;
import net.minecraft.block.state.IBlockState;
import com.sqc.nuclearsq.compat.block.StateBuilder;
import com.sqc.nuclearsq.compat.block.BlockStateProperties;
import net.minecraft.block.properties.PropertyBool;
import com.sqc.nuclearsq.compat.block.BlockStateProperties.DoubleBlockHalf;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.util.math.RayTraceResult;
import com.sqc.nuclearsq.compat.block.CollisionContext;
import com.sqc.nuclearsq.compat.shape.Shapes;
import com.sqc.nuclearsq.compat.shape.VoxelShape;

public class RtgBlock extends com.sqc.nuclearsq.compat.block.SqBlock implements EntityBlock {
    public static final PropertyBool LOADED = PropertyBool.create("loaded");
    public static final PropertyEnum<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    private static final VoxelShape LOWER = Shapes.or(com.sqc.nuclearsq.compat.block.SqBlock.box(0, 0, 0, 16, 3, 16), com.sqc.nuclearsq.compat.block.SqBlock.box(2, 3, 2, 14, 5, 14), com.sqc.nuclearsq.compat.block.SqBlock.box(3, 5, 3, 13, 16, 13),
            com.sqc.nuclearsq.compat.block.SqBlock.box(0, 5, 7, 16, 16, 9), com.sqc.nuclearsq.compat.block.SqBlock.box(7, 5, 0, 9, 16, 16));
    private static final VoxelShape UPPER = Shapes.or(com.sqc.nuclearsq.compat.block.SqBlock.box(3, 0, 3, 13, 10, 13), com.sqc.nuclearsq.compat.block.SqBlock.box(2, 10, 2, 14, 12, 14), com.sqc.nuclearsq.compat.block.SqBlock.box(4, 12, 4, 12, 16, 12),
            com.sqc.nuclearsq.compat.block.SqBlock.box(0, 0, 7, 16, 10, 9), com.sqc.nuclearsq.compat.block.SqBlock.box(7, 0, 0, 9, 10, 16));

    public RtgBlock(com.sqc.nuclearsq.compat.reg.BlockProps props) {
        super(props);
        registerDefaultState(blockState.getBaseState().withProperty(LOADED, false).withProperty(HALF, DoubleBlockHalf.LOWER));
    }

    public static void place(World world, BlockPos pos) {
        IBlockState lower = PowerRegistry.RTG.get().getDefaultState();
        com.sqc.nuclearsq.compat.block.ExtraStates.set(world, pos.up(), lower.withProperty(HALF, DoubleBlockHalf.UPPER), 3);
        com.sqc.nuclearsq.compat.block.ExtraStates.set(world, pos, lower, 3);
    }

    @Override
    protected void createBlockStateDefinition(StateBuilder<Block, IBlockState> builder) {
        builder.add(LOADED, HALF);
    }

    @Nullable
    @Override
    public IBlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockPos pos = ctx.getClickedPos();
        World world = ctx.getLevel();
        if (pos.getY() >= com.sqc.nuclearsq.compat.M12.getMaxBuildHeight(world) - 1 || !com.sqc.nuclearsq.compat.M12.canBeReplaced(world.getBlockState(pos.up()), ctx)) return null;
        return defaultBlockState();
    }

    @Override
    public void setPlacedBy(World world, BlockPos pos, IBlockState st, @Nullable net.minecraft.entity.EntityLivingBase by, ItemStack stack) {
        com.sqc.nuclearsq.compat.block.ExtraStates.set(world, pos.up(), st.withProperty(HALF, DoubleBlockHalf.UPPER), 3);
    }

    @Override
    protected IBlockState updateShape(IBlockState st, EnumFacing dir, IBlockState other, World world, BlockPos pos, BlockPos otherPos) {
        if (dir.getAxis() == EnumFacing.Axis.Y) {
            boolean lower = st.getValue(HALF) == DoubleBlockHalf.LOWER;
            if (dir == (lower ? EnumFacing.UP : EnumFacing.DOWN) && !(other.getBlock() == this && other.getValue(HALF) != st.getValue(HALF))) {
                return Blocks.AIR.getDefaultState();
            }
        }
        return super.updateShape(st, dir, other, world, pos, otherPos);
    }

    @Override
    public IBlockState playerWillDestroy(World world, BlockPos pos, IBlockState st, EntityPlayer player) {
        if (!world.isRemote && st.getValue(HALF) == DoubleBlockHalf.UPPER) {
            BlockPos below = pos.down();
            IBlockState b = world.getBlockState(below);
            if (b.getBlock() == this && b.getValue(HALF) == DoubleBlockHalf.LOWER) {
                if (!player.isCreative()) com.sqc.nuclearsq.compat.M12.dropResources(b, world, below, world.getTileEntity(below), player, player.getHeldItemMainhand());
                com.sqc.nuclearsq.compat.block.ExtraStates.set(world, below, Blocks.AIR.getDefaultState(), 3 | 0);
            }
        }
        return super.playerWillDestroy(world, pos, st, player);
    }

    private static BlockPos base(IBlockState st, BlockPos pos) {
        return st.getValue(HALF) == DoubleBlockHalf.LOWER ? pos : pos.down();
    }

    @Override
    protected VoxelShape getShape(IBlockState state, IBlockAccess world, BlockPos pos, CollisionContext ctx) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? LOWER : UPPER;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, IBlockState state, World world, BlockPos pos, EntityPlayer player,
            EnumHand hand, RayTraceResult hit) {
        if (!(stack.getItem() instanceof RtgCapsuleItem)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (world.isRemote) return ItemInteractionResult.SUCCESS;
        if (world.getTileEntity(base(state, pos)) instanceof RtgBlockEntity be) {
            if (be.hasCapsule()) {
                player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.rtg.full"), true);
            } else if (be.insert(stack)) {
                if (!player.capabilities.isCreativeMode) stack.shrink(1);
                world.playSound(null, pos, net.minecraft.init.SoundEvents.BLOCK_IRON_TRAPDOOR_CLOSE, SoundCategory.BLOCKS, 0.8f, 0.7f);
            }
        }
        return ItemInteractionResult.CONSUME;
    }

    @Override
    protected EnumActionResult useWithoutItem(IBlockState state, World world, BlockPos pos, EntityPlayer player, RayTraceResult hit) {
        if (!world.isRemote && world.getTileEntity(base(state, pos)) instanceof RtgBlockEntity be) {
            if (player.isSneaking() && be.hasCapsule()) {
                ItemStack out = be.take();
                if (!player.inventory.addItemStackToInventory(out)) com.sqc.nuclearsq.compat.M12.drop(player, out, false);
                world.playSound(null, pos, net.minecraft.init.SoundEvents.BLOCK_IRON_TRAPDOOR_OPEN, SoundCategory.BLOCKS, 0.8f, 0.7f);
            } else if (!be.hasCapsule()) {
                player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.rtg.empty"), true);
            } else if (be.rate() <= 0 && be.capsule().getItemDamage() >= RtgBlockEntity.CAPSULE_STEPS) {
                player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.rtg.spent"), true);
            } else {
                player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.rtg.status", be.rate(), be.peak(),
                        be.delivered(), be.remainingPercent()), true);
            }
        }
        return EnumActionResult.SUCCESS;
    }

    @Override
    protected void onRemove(IBlockState state, World world, BlockPos pos, IBlockState newState, boolean moved) {
        if (!world.isRemote && newState.getBlock() != this && state.getValue(HALF) == DoubleBlockHalf.LOWER && world.getTileEntity(pos) instanceof RtgBlockEntity be && be.hasCapsule()) {
            com.sqc.nuclearsq.compat.M12.popResource(world, pos, be.capsule());
        }
        super.onRemove(state, world, pos, newState, moved);
    }

    @Override
    public void appendHoverText(ItemStack stack, com.sqc.nuclearsq.compat.block.TooltipContext context, List<ITextComponent> tooltip, ITooltipFlag flag) {
        tooltip.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("block.nuclearsq.rtg_sqc.tip", RtgBlockEntity.PEAK).withStyle(TextFormatting.GRAY));
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(BlockPos pos, IBlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? new RtgBlockEntity(pos, state) : null;
    }

    @Nullable
    @Override
    public <T extends TileEntity> BlockEntityTicker<T> getTicker(World world, IBlockState state, BlockEntityType<T> type) {
        if (world.isRemote || type != PowerRegistry.RTG_BE.get()) return null;
        return (lvl, pos, st, be) -> ((RtgBlockEntity) be).serverTick();
    }
}
