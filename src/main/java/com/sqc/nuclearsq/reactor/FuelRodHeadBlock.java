package com.sqc.nuclearsq.reactor;

import javax.annotation.Nullable;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.EnumActionResult;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import net.minecraft.world.IBlockAccess;
import net.minecraft.block.Block;
import com.sqc.nuclearsq.compat.block.RenderShape;
import net.minecraft.block.state.IBlockState;
import com.sqc.nuclearsq.compat.block.StateBuilder;
import net.minecraft.block.properties.PropertyInteger;
import com.sqc.nuclearsq.compat.block.CollisionContext;
import com.sqc.nuclearsq.compat.shape.Shapes;
import com.sqc.nuclearsq.compat.shape.VoxelShape;
import net.minecraft.util.math.RayTraceResult;
import com.sqc.nuclearsq.multiblock.Waterlog;
import net.minecraft.util.EnumFacing;
import com.sqc.nuclearsq.compat.block.BlockPlaceContext;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;

public class FuelRodHeadBlock extends com.sqc.nuclearsq.compat.block.SqBlock {
    public static final int ROD_BLOCKS = 4;
    public static final PropertyInteger HULL = PropertyInteger.create("hull", 1, 4);

    private final int tier;

    public FuelRodHeadBlock(com.sqc.nuclearsq.compat.reg.BlockProps properties) {
        this(properties, 1);
    }

    public FuelRodHeadBlock(com.sqc.nuclearsq.compat.reg.BlockProps properties, int tier) {
        super(properties);
        this.tier = tier;
        registerDefaultState(blockState.getBaseState().withProperty(Waterlog.WATERLOGGED, false)
                .withProperty(HULL, 1)
                .withProperty(ReactorProps.ROD_FORMED, false)
                .withProperty(ReactorProps.DRIVEN, false)
                .withProperty(ReactorProps.GLOWING, false));
    }

    @Override
    protected void createBlockStateDefinition(StateBuilder<Block, IBlockState> builder) {
        builder.add(ReactorProps.ROD_FORMED, ReactorProps.DRIVEN, ReactorProps.GLOWING, HULL, Waterlog.WATERLOGGED);
    }

    public int tier() {
        return tier;
    }

    public int maxHull() {
        return Math.max(2, tier);
    }

    @Override
    protected VoxelShape getShape(IBlockState state, IBlockAccess world, BlockPos pos, CollisionContext ctx) {
        return state.getValue(ReactorProps.DRIVEN) ? Shapes.empty() : Shapes.block();
    }

    private static final VoxelShape HEAD_BOX = com.sqc.nuclearsq.compat.block.SqBlock.box(1, 0, 1, 15, 16, 15);

    @Override
    protected VoxelShape getCollisionShape(IBlockState state, IBlockAccess world, BlockPos pos, CollisionContext ctx) {
        return state.getValue(ReactorProps.DRIVEN) ? Shapes.empty() : HEAD_BOX;
    }

    @Override
    protected RenderShape getRenderShape(IBlockState state) {
        return state.getValue(ReactorProps.DRIVEN) ? RenderShape.INVISIBLE : RenderShape.MODEL;
    }

    @Override
    protected EnumActionResult useWithoutItem(IBlockState state, World world, BlockPos pos, EntityPlayer player,
                                               RayTraceResult hit) {
        if (world.isRemote) return EnumActionResult.SUCCESS;

        if (state.getValue(ReactorProps.ROD_FORMED)) {
            setRodFormed(world, pos, false);
            player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.rod_disassembled"), true);
            return EnumActionResult.SUCCESS;
        }

        int missing = countMissing(world, pos);
        if (missing > 0) {
            player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.rod_incomplete", missing), true);
            return EnumActionResult.SUCCESS;
        }
        int needed = strongestHull(world, pos);
        if (needed > maxHull()) {
            player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.rod_docker_too_weak", needed), true);
            return EnumActionResult.SUCCESS;
        }
        setRodFormed(world, pos, true);
        player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.rod_assembled"), true);
        return EnumActionResult.SUCCESS;
    }

    private static int countMissing(World world, BlockPos head) {
        int missing = 0;
        for (int i = 1; i <= ROD_BLOCKS; i++) {
            if (!(world.getBlockState(head.down(i)).getBlock() instanceof FuelRodBlock)) missing++;
        }
        return missing;
    }

    private static int strongestHull(World world, BlockPos head) {
        int max = 0;
        for (int i = 1; i <= ROD_BLOCKS; i++) max = Math.max(max, FuelRodBlock.tier(world.getBlockState(head.down(i))));
        return max;
    }

    private static int weakestHull(World world, BlockPos head) {
        int min = 4;
        for (int i = 1; i <= ROD_BLOCKS; i++) {
            int t = FuelRodBlock.tier(world.getBlockState(head.down(i)));
            if (t > 0) min = Math.min(min, t);
        }
        return min;
    }

    @Override
    protected void onRemove(IBlockState state, World world, BlockPos pos, IBlockState newState, boolean moved) {
        if (!world.isRemote && newState.getBlock() != this && state.getValue(ReactorProps.ROD_FORMED)) setRodFormed(world, pos, false);
        super.onRemove(state, world, pos, newState, moved);
    }

    static void rodBlockRemoved(World world, BlockPos pos) {
        for (int i = 1; i <= ROD_BLOCKS; i++) {
            IBlockState st = world.getBlockState(pos.up(i));
            if (st.getBlock() instanceof FuelRodHeadBlock) {
                if (st.getValue(ReactorProps.ROD_FORMED)) setRodFormed(world, pos.up(i), false);
                return;
            }
            if (!(st.getBlock() instanceof FuelRodBlock)) return;
        }
    }

    private static void setRodFormed(World world, BlockPos head, boolean value) {
        int hull = value ? weakestHull(world, head) : 1;
        for (int i = 0; i <= ROD_BLOCKS; i++) {
            BlockPos p = head.down(i);
            IBlockState st = world.getBlockState(p);
            if (!st.getPropertyKeys().contains(ReactorProps.ROD_FORMED)) continue;
            IBlockState next = st.withProperty(ReactorProps.ROD_FORMED, value);
            if (next.getPropertyKeys().contains(ReactorProps.GLOWING)) {
                next = next.withProperty(ReactorProps.GLOWING, value);
            }
            if (next.getPropertyKeys().contains(HULL)) next = next.withProperty(HULL, hull);
            if (!value && next.getPropertyKeys().contains(ReactorProps.DRIVEN)) {
                next = next.withProperty(ReactorProps.DRIVEN, false);
            }
            if (next != st) com.sqc.nuclearsq.compat.block.ExtraStates.set(world, p, next, 3);
        }
    }

    @Override
    public IBlockState getStateForPlacement(BlockPlaceContext ctx) {
        return Waterlog.place(super.getStateForPlacement(ctx), ctx);
    }

    public boolean canPlaceLiquid(@Nullable EntityPlayer player, IBlockAccess world, BlockPos pos, IBlockState state, Fluid fluid) {
        return Waterlog.canFlowIn(state, fluid);
    }

    public boolean placeLiquid(World world, BlockPos pos, IBlockState state) {
        return Waterlog.flowIn(world, pos, state);
    }


    @Override
    protected IBlockState updateShape(IBlockState state, EnumFacing dir, IBlockState neighbor, World world, BlockPos pos,
                                     BlockPos neighborPos) {
        Waterlog.tick(state, world, pos);
        Waterlog.recheck(state, world, pos);
        return super.updateShape(state, dir, neighbor, world, pos, neighborPos);
    }

    @Override
    protected void onPlace(IBlockState state, World world, BlockPos pos, IBlockState old, boolean moved) {
        super.onPlace(state, world, pos, old, moved);
        Waterlog.recheck(state, world, pos);
    }

    @Override
    protected void tick(IBlockState state, net.minecraft.world.WorldServer world, BlockPos pos, java.util.Random random) {
        Waterlog.drainIfDry(state, world, pos);
    }
}
