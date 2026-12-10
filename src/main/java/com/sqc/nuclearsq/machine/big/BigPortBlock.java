package com.sqc.nuclearsq.machine.big;

import com.sqc.nuclearsq.turbine.TurbinePartBlock;

import javax.annotation.Nullable;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumActionResult;
import com.sqc.nuclearsq.compat.block.ItemInteractionResult;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import com.sqc.nuclearsq.compat.block.EntityBlock;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.RayTraceResult;

public class BigPortBlock extends TurbinePartBlock implements EntityBlock {
    private final BigPortKind kind;

    public BigPortBlock(com.sqc.nuclearsq.compat.reg.BlockProps properties, BigPortKind kind) {
        super(properties);
        this.kind = kind;
    }

    public BigPortKind kind() {
        return kind;
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(BlockPos pos, IBlockState state) {
        return new BigPortBlockEntity(pos, state);
    }

    @Override
    protected boolean isSignalSource(IBlockState state) {
        return kind == BigPortKind.SIGNAL;
    }

    @Override
    protected int getSignal(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing direction) {
        TileEntity te = world.getTileEntity(pos);
        if (kind == BigPortKind.SIGNAL && te instanceof BigPortBlockEntity) {
            return ((BigPortBlockEntity) te).signal();
        }
        return 0;
    }

    @Override
    protected boolean hasAnalogOutputSignal(IBlockState state) {
        return kind == BigPortKind.TERMINAL;
    }

    @Override
    protected int getAnalogOutputSignal(IBlockState state, World world, BlockPos pos) {
        TileEntity te = world.getTileEntity(pos);
        BigMachineBlockEntity c = (te instanceof BigPortBlockEntity) ? ((BigPortBlockEntity) te).findController() : null;
        return c == null ? 0 : c.comparator();
    }

    @Override
    protected EnumActionResult useWithoutItem(IBlockState state, World world, BlockPos pos, EntityPlayer player, RayTraceResult hit) {
        if (!world.isRemote) {
            TileEntity te = world.getTileEntity(pos);
            if (te instanceof BigPortBlockEntity) {
                BigPortBlockEntity be = (BigPortBlockEntity) te;
                BigMachineBlockEntity c = kind == BigPortKind.TERMINAL ? be.findController() : null;
                if (c != null && player instanceof net.minecraft.entity.player.EntityPlayerMP) {
                    c.use((net.minecraft.entity.player.EntityPlayerMP) player);
                } else {
                    be.sendInfo(player);
                }
            }
        }
        return EnumActionResult.SUCCESS;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, IBlockState state, World world, BlockPos pos,
                                              EntityPlayer player, EnumHand hand, RayTraceResult hit) {
        if (stack.isEmpty()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        TileEntity te = world.getTileEntity(pos);
        if (kind == BigPortKind.ITEM && com.sqc.nuclearsq.spent.SpentFuel.isWaste(stack) && te instanceof BigPortBlockEntity) {
            BigPortBlockEntity pb = (BigPortBlockEntity) te;
            BigMachineBlockEntity c = pb.findController();
            if (c != null && (c.machine() == BigMachine.WASTE_REPOSITORY
                    || c.machine() == BigMachine.SPENT_FUEL_RACK && com.sqc.nuclearsq.spent.SpentFuel.isSpentRod(stack))) {
                if (!world.isRemote) c.acceptHeld(player, hand);
                return ItemInteractionResult.sidedSuccess(world.isRemote);
            }
        }
        if (kind.isFluid() && net.minecraftforge.fluids.FluidUtil.getFluidHandler(stack) != null && te instanceof BigPortBlockEntity) {
            BigPortBlockEntity pb = (BigPortBlockEntity) te;
            BigMachineBlockEntity c = pb.findController();
            if (c != null && c.machine() == BigMachine.FLUID_BUFFER) {
                if (!world.isRemote) c.acceptHeld(player, hand);
                return ItemInteractionResult.sidedSuccess(world.isRemote);
            }
        }
        return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    }
}
