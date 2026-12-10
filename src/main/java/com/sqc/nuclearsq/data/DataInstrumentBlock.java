package com.sqc.nuclearsq.data;

import javax.annotation.Nullable;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumActionResult;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import com.sqc.nuclearsq.compat.block.EntityBlock;
import net.minecraft.tileentity.TileEntity;
import com.sqc.nuclearsq.compat.block.BlockEntityTicker;
import com.sqc.nuclearsq.compat.block.BlockEntityType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.RayTraceResult;

public class DataInstrumentBlock extends DataPanelBlock implements EntityBlock {
    public static final int GAUGE = 0, BAR = 1, DISPLAY = 2;
    public final int kind;

    public DataInstrumentBlock(com.sqc.nuclearsq.compat.reg.BlockProps props, int kind) {
        super(props, true, 1, 1, 0, 15, 15, 3);
        this.kind = kind;
    }

    @Override
    protected EnumActionResult useWithoutItem(IBlockState state, World world, BlockPos pos, EntityPlayer player, RayTraceResult hit) {
        if (!world.isRemote && world.getTileEntity(pos) instanceof DataInstrumentBlockEntity be) be.cycle(player, player.isSneaking());
        return EnumActionResult.SUCCESS;
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(BlockPos pos, IBlockState state) {
        return new DataInstrumentBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends TileEntity> BlockEntityTicker<T> getTicker(World world, IBlockState state, BlockEntityType<T> type) {
        if (world.isRemote || type != DataRegistry.INSTRUMENT_BE.get()) return null;
        return (lvl, pos, st, be) -> ((DataInstrumentBlockEntity) be).serverTick();
    }

    @Override
    protected boolean hasAnalogOutputSignal(IBlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(IBlockState state, World world, BlockPos pos) {
        return world.getTileEntity(pos) instanceof DataInstrumentBlockEntity be ? be.comparator() : 0;
    }
}
