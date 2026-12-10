package com.sqc.nuclearsq.machine.big;

import com.sqc.nuclearsq.reactor.ReactorProps;
import com.sqc.nuclearsq.registry.BigMachineRegistry;

import javax.annotation.Nullable;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumActionResult;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import com.sqc.nuclearsq.compat.block.EntityBlock;
import net.minecraft.world.IBlockAccess;
import com.sqc.nuclearsq.compat.shape.Shapes;
import com.sqc.nuclearsq.compat.shape.VoxelShape;
import com.sqc.nuclearsq.compat.block.RenderShape;
import net.minecraft.tileentity.TileEntity;
import com.sqc.nuclearsq.compat.block.BlockEntityTicker;
import com.sqc.nuclearsq.compat.block.BlockEntityType;
import net.minecraft.block.state.IBlockState;
import com.sqc.nuclearsq.compat.block.StateBuilder;
import net.minecraft.util.math.RayTraceResult;
import com.sqc.nuclearsq.multiblock.Waterlog;
import net.minecraft.util.EnumFacing;
import com.sqc.nuclearsq.compat.block.BlockPlaceContext;
import net.minecraft.world.World;

public class BigMachineControllerBlock extends com.sqc.nuclearsq.compat.block.SqBlock implements EntityBlock {
    private final BigMachine machine;

    public BigMachineControllerBlock(com.sqc.nuclearsq.compat.reg.BlockProps properties, BigMachine machine) {
        super(properties);
        this.machine = machine;
        registerDefaultState(blockState.getBaseState().withProperty(Waterlog.WATERLOGGED, false).withProperty(ReactorProps.FORMED, false));
    }

    public BigMachine machine() {
        return machine;
    }

    @Override
    protected void createBlockStateDefinition(StateBuilder<Block, IBlockState> builder) {
        builder.add(ReactorProps.FORMED, Waterlog.WATERLOGGED);
    }

    @Override
    protected RenderShape getRenderShape(IBlockState state) {
        if (!state.getValue(ReactorProps.FORMED)) return RenderShape.MODEL;
        return machine.chunkBaked() && com.sqc.nuclearsq.NuclearClientConfig.chunkBaking() ? RenderShape.MODEL : RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getOcclusionShape(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state.getValue(ReactorProps.FORMED) ? Shapes.empty() : super.getOcclusionShape(state, world, pos);
    }

    @Override
    protected boolean useShapeForLightOcclusion(IBlockState state) {
        return lightTight(state);
    }

    private boolean lightTight(IBlockState state) {
        return machine == BigMachine.CONTAINMENT && state.getValue(ReactorProps.FORMED);
    }

    @Override
    protected int getLightBlock(IBlockState state, IBlockAccess world, BlockPos pos) {
        return lightTight(state) ? 15 : super.getLightBlock(state, world, pos);
    }

    @Override
    protected void onRemove(IBlockState state, World world, BlockPos pos, IBlockState newState, boolean movedByPiston) {
        com.sqc.nuclearsq.kit.KitMarks.removed(state, world, pos, newState);
        if (!com.sqc.nuclearsq.compat.M12.is(state, newState.getBlock()) && world.getTileEntity(pos) instanceof BigMachineBlockEntity be) {
            be.onBroken();
        }
        super.onRemove(state, world, pos, newState, movedByPiston);
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(BlockPos pos, IBlockState state) {
        return new BigMachineBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends TileEntity> BlockEntityTicker<T> getTicker(World world, IBlockState state, BlockEntityType<T> type) {
        if (type != BigMachineRegistry.CONTROLLER_BE.get()) return null;
        if (world.isRemote) {
            return machine == BigMachine.CONTROL_ROD_DRIVE || machine == BigMachine.SPENT_FUEL_RACK || machine == BigMachine.PARTICLE_ASSEMBLER
                    ? (l, p, s, be) -> ((BigMachineBlockEntity) be).clientTick() : null;
        }
        return (l, p, s, be) -> ((BigMachineBlockEntity) be).serverTick();
    }

    @Override
    protected EnumActionResult useWithoutItem(IBlockState state, World world, BlockPos pos, EntityPlayer player, RayTraceResult hit) {
        if (!world.isRemote && world.getTileEntity(pos) instanceof BigMachineBlockEntity be) {
            if (machine == BigMachine.CONTAINMENT && player.isSneaking()) be.toggleDoor(player);
            else if (!(player.isSneaking() && be.removePart(player))) be.use(player);
        }
        return EnumActionResult.SUCCESS;
    }

    @Override
    protected void neighborChanged(IBlockState state, World world, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean movedByPiston) {
        super.neighborChanged(state, world, pos, neighborBlock, neighborPos, movedByPiston);
        if (machine == BigMachine.CONTAINMENT && !world.isRemote && world.getTileEntity(pos) instanceof BigMachineBlockEntity be) {
            be.doorRedstone();
        }
    }

    @Override
    protected com.sqc.nuclearsq.compat.block.ItemInteractionResult useItemOn(net.minecraft.item.ItemStack stack, IBlockState state, World world,
            BlockPos pos, EntityPlayer player, net.minecraft.util.EnumHand hand, RayTraceResult hit) {
        if (machine == BigMachine.WASTE_REPOSITORY && com.sqc.nuclearsq.spent.SpentFuel.isWaste(stack)
                || machine == BigMachine.SPENT_FUEL_RACK && com.sqc.nuclearsq.spent.SpentFuel.isSpentRod(stack)
                || machine == BigMachine.FLUID_BUFFER && net.minecraftforge.fluids.FluidUtil.getFluidHandler(stack) != null) {
            if (!world.isRemote && world.getTileEntity(pos) instanceof BigMachineBlockEntity be) be.acceptHeld(player, hand);
            return com.sqc.nuclearsq.compat.block.ItemInteractionResult.sidedSuccess(world.isRemote);
        }
        if (machine == BigMachine.CONTROL_ROD_DRIVE && (com.sqc.nuclearsq.reactor.PartStages.moderatorStage(stack) > 0
                || com.sqc.nuclearsq.reactor.PartStages.coolerStage(stack) > 0
                || com.sqc.nuclearsq.compat.M12.is(stack, com.sqc.nuclearsq.registry.CatalogRegistry.ITEM_MAP.get("boric_acid_sqc").get()))) {
            if (!world.isRemote && world.getTileEntity(pos) instanceof BigMachineBlockEntity be) be.installPart(player, hand);
            return com.sqc.nuclearsq.compat.block.ItemInteractionResult.sidedSuccess(world.isRemote);
        }
        if (machine == BigMachine.EMERGENCY_COOLING && com.sqc.nuclearsq.compat.M12.is(stack, com.sqc.nuclearsq.registry.CatalogRegistry.ITEM_MAP.get("boric_acid_sqc").get())) {
            if (!world.isRemote && world.getTileEntity(pos) instanceof BigMachineBlockEntity be) be.stockBoron(player, hand);
            return com.sqc.nuclearsq.compat.block.ItemInteractionResult.sidedSuccess(world.isRemote);
        }
        if (stack.getItem() instanceof com.sqc.nuclearsq.transport.OverheadWireItem) {
            return com.sqc.nuclearsq.compat.block.ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        return com.sqc.nuclearsq.compat.block.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    public IBlockState getStateForPlacement(BlockPlaceContext ctx) {
        return Waterlog.place(super.getStateForPlacement(ctx), ctx);
    }

    // 1.12: no waterlogged fluid state (WATERLOGGED stays in the state for placement/ticks)

    @Override
    protected IBlockState updateShape(IBlockState state, EnumFacing dir, IBlockState neighbor, World world, BlockPos pos,
                                     BlockPos neighborPos) {
        Waterlog.tick(state, world, pos);
        return super.updateShape(state, dir, neighbor, world, pos, neighborPos);
    }

    @Override
    protected java.util.List<net.minecraft.item.ItemStack> getDrops(IBlockState state, com.sqc.nuclearsq.compat.block.LootParams params) {
        return com.sqc.nuclearsq.kit.KitMarks.drops(params, () -> super.getDrops(state, params));
    }

    @Override
    public net.minecraft.block.material.EnumPushReaction getPistonPushReaction(IBlockState state) {
        return net.minecraft.block.material.EnumPushReaction.BLOCK;
    }
}
