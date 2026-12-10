package com.sqc.nuclearsq.multiblock;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import com.sqc.nuclearsq.compat.tags.FluidTags;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import com.sqc.nuclearsq.compat.block.BlockPlaceContext;
import net.minecraft.world.World;
import net.minecraft.block.state.IBlockState;
import com.sqc.nuclearsq.compat.block.BlockStateProperties;
import net.minecraft.block.properties.PropertyBool;
import net.minecraftforge.fluids.Fluid;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.Material;
import net.minecraftforge.fluids.FluidRegistry;

public final class Waterlog {
    private Waterlog() {}

    public static final PropertyBool WATERLOGGED = BlockStateProperties.WATERLOGGED;

    /** 1.12 has no fluid states: a position "is water" when it holds a water block; a source when its level is 0 */
    private static boolean water(IBlockState st) { return st.getMaterial() == Material.WATER; }
    private static boolean source(IBlockState st) { return water(st) && st.getBlock() instanceof BlockLiquid && st.getValue(BlockLiquid.LEVEL) == 0; }

    public static IBlockState place(IBlockState state, BlockPlaceContext ctx) {
        return state == null ? null : state.withProperty(WATERLOGGED, source(ctx.getLevel().getBlockState(ctx.getClickedPos())));
    }

    public static IBlockState at(IBlockState state, World world, BlockPos pos) {
        return state.getPropertyKeys().contains(WATERLOGGED)
                ? state.withProperty(WATERLOGGED, source(world.getBlockState(pos)))
                : state;
    }

    /** original: schedule the contained water's fluid tick. 1.12: rods/heads re-check whether water flows in or dries up */
    public static void tick(IBlockState state, World world, BlockPos pos) {
        if (!world.isRemote && flowsIn(state)) world.scheduleUpdate(pos, state.getBlock(), 5);
    }

    public static boolean canFlowIn(IBlockState state, Fluid fluid) {
        return !state.getValue(WATERLOGGED) && fluid == FluidRegistry.WATER;
    }

    /** 1.12 stand-in for vanilla water flowing into a waterloggable block (called from the block tick) */
    public static boolean flowIn(World world, BlockPos pos, IBlockState state) {
        if (!canFlowIn(state, FluidRegistry.WATER) || !fed(world, pos)) return false;
        if (!world.isRemote) {
            com.sqc.nuclearsq.compat.block.ExtraStates.set(world, pos, state.withProperty(WATERLOGGED, true), 3);
            recheck(state.withProperty(WATERLOGGED, true), world, pos);
        }
        return true;
    }

    static boolean flowsIn(IBlockState st) {
        return st.getBlock() instanceof com.sqc.nuclearsq.reactor.FuelRodBlock || st.getBlock() instanceof com.sqc.nuclearsq.reactor.FuelRodHeadBlock;
    }

    private static final int SEARCH_MAX = 512;
    private static final EnumFacing[] FEED_DIRS = {EnumFacing.NORTH, EnumFacing.SOUTH, EnumFacing.WEST, EnumFacing.EAST, EnumFacing.UP};

    static boolean fed(IBlockAccess world, BlockPos pos) {
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> todo = new ArrayDeque<>();
        seen.add(pos);
        todo.add(pos);
        while (!todo.isEmpty()) {
            BlockPos p = todo.poll();
            for (EnumFacing d : FEED_DIRS) {
                BlockPos q = p.offset(d);
                IBlockState st = world.getBlockState(q);
                if (flowsIn(st)) {
                    if (!st.getValue(WATERLOGGED) || !seen.add(q)) continue;
                    if (seen.size() > SEARCH_MAX) return true;
                    todo.add(q);
                } else {
                    if (water(st) && (source(st) || d == EnumFacing.UP)) return true;
                }
            }
        }
        return false;
    }

    public static void recheck(IBlockState state, World world, BlockPos pos) {
        if (state.getValue(WATERLOGGED) && !world.isRemote) world.scheduleUpdate(pos, state.getBlock(), 1);
    }

    public static void drainIfDry(IBlockState state, World world, BlockPos pos) {
        if (state.getValue(WATERLOGGED) && !fed(world, pos)) com.sqc.nuclearsq.compat.block.ExtraStates.set(world, pos, state.withProperty(WATERLOGGED, false), 3);
        else flowIn(world, pos, state);
    }

    public static IBlockState leftover(IBlockState state) {
        return state.getPropertyKeys().contains(WATERLOGGED) && state.getValue(WATERLOGGED)
                ? net.minecraft.init.Blocks.WATER.getDefaultState()
                : net.minecraft.init.Blocks.AIR.getDefaultState();
    }
}
