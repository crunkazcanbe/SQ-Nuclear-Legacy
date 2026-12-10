package com.sqc.nuclearsq.reactor;

import javax.annotation.Nullable;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.block.Block;
import com.sqc.nuclearsq.compat.block.EntityBlock;
import com.sqc.nuclearsq.compat.block.RenderShape;
import net.minecraft.world.World;
import net.minecraft.tileentity.TileEntity;
import com.sqc.nuclearsq.compat.block.BlockEntityTicker;
import com.sqc.nuclearsq.compat.block.BlockEntityType;
import com.sqc.nuclearsq.registry.ReactorRegistry;
import net.minecraft.block.state.IBlockState;
import com.sqc.nuclearsq.compat.block.StateBuilder;
import com.sqc.nuclearsq.compat.block.CollisionContext;
import com.sqc.nuclearsq.compat.shape.Shapes;
import com.sqc.nuclearsq.compat.shape.VoxelShape;
import net.minecraft.block.properties.PropertyInteger;
import com.sqc.nuclearsq.multiblock.Waterlog;
import net.minecraft.util.EnumFacing;
import com.sqc.nuclearsq.compat.block.BlockPlaceContext;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;
import net.minecraft.entity.player.EntityPlayer;

public class FuelRodBlock extends com.sqc.nuclearsq.compat.block.SqBlock implements EntityBlock {
    public static final PropertyInteger CHARGE = PropertyInteger.create("charge", 0, 4);
    public static final float TIER1_OUTPUT = 1.0f, TIER2_OUTPUT = 3.75f, TIER3_OUTPUT = 7.5f, TIER4_OUTPUT = 12.5f;
    private static final float[] OUTPUT = {TIER1_OUTPUT, TIER2_OUTPUT, TIER3_OUTPUT, TIER4_OUTPUT};

    private final int tier;

    public static int tier(IBlockState state) {
        return state.getBlock() instanceof FuelRodBlock f ? f.tier : 0;
    }

    public static float output(IBlockState state) {
        return state.getBlock() instanceof FuelRodBlock f ? OUTPUT[f.tier - 1] : TIER1_OUTPUT;
    }

    public FuelRodBlock(com.sqc.nuclearsq.compat.reg.BlockProps properties) {
        this(properties, 1);
    }

    public FuelRodBlock(com.sqc.nuclearsq.compat.reg.BlockProps properties, int tier) {
        super(properties);
        this.tier = tier;
        registerDefaultState(blockState.getBaseState().withProperty(Waterlog.WATERLOGGED, false)
                .withProperty(CHARGE, 4)
                .withProperty(ReactorProps.ROD_FORMED, false)
                .withProperty(ReactorProps.DRIVEN, false)
                .withProperty(ReactorProps.GLOWING, false));
    }

    @Override
    protected void createBlockStateDefinition(StateBuilder<Block, IBlockState> builder) {
        builder.add(CHARGE, ReactorProps.ROD_FORMED, ReactorProps.DRIVEN, ReactorProps.GLOWING, Waterlog.WATERLOGGED);
    }

    @Override
    protected VoxelShape getShape(IBlockState state, IBlockAccess world, BlockPos pos, CollisionContext ctx) {
        return state.getValue(ReactorProps.DRIVEN) ? Shapes.empty() : Shapes.block();
    }

    private static final VoxelShape ROD_BOX = com.sqc.nuclearsq.compat.block.SqBlock.box(2, 0, 2, 14, 16, 14);

    @Override
    protected VoxelShape getCollisionShape(IBlockState state, IBlockAccess world, BlockPos pos, CollisionContext ctx) {
        return state.getValue(ReactorProps.DRIVEN) ? Shapes.empty() : ROD_BOX;
    }

    @Override
    protected RenderShape getRenderShape(IBlockState state) {
        boolean hidden = state.getValue(ReactorProps.ROD_FORMED) || state.getValue(ReactorProps.DRIVEN);
        return hidden ? RenderShape.INVISIBLE : RenderShape.MODEL;
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(BlockPos pos, IBlockState state) {
        return new FuelRodBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends TileEntity> BlockEntityTicker<T> getTicker(World world, IBlockState state, BlockEntityType<T> type) {
        return world.isRemote || type != ReactorRegistry.FUEL_ROD_BE.get() ? null
                : (l, p, s, be) -> ((FuelRodBlockEntity) be).serverTick();
    }

    @Override
    protected void onRemove(IBlockState state, World world, BlockPos pos, IBlockState newState, boolean moved) {
        if (!world.isRemote && newState.getBlock() != this && state.getValue(ReactorProps.ROD_FORMED)) FuelRodHeadBlock.rodBlockRemoved(world, pos);
        super.onRemove(state, world, pos, newState, moved);
    }

    @Override
    protected java.util.List<net.minecraft.item.ItemStack> getDrops(IBlockState state, com.sqc.nuclearsq.compat.block.LootParams params) {
        if (params.getOptionalParameter(com.sqc.nuclearsq.compat.block.LootContextParams.BLOCK_ENTITY) instanceof FuelRodBlockEntity f
                && f.isCooled()) {
            return java.util.List.of(new net.minecraft.item.ItemStack(com.sqc.nuclearsq.registry.SpentFuelRegistry.SPENT_FUEL.get()));
        }
        return super.getDrops(state, params);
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
