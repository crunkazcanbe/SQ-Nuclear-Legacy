package com.sqc.nuclearsq.data;

import javax.annotation.Nullable;

import com.sqc.nuclearsq.compat.dfu.MapCodec;
import com.sqc.nuclearsq.radiation.RadiationManager;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import com.sqc.nuclearsq.compat.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.state.IBlockState;

public class AreaSensorBlock extends AreaMonitorBlock {
    public static final MapCodec<AreaSensorBlock> CODEC = null; // 1.12: block codecs unused

    public AreaSensorBlock(com.sqc.nuclearsq.compat.reg.BlockProps props) {
        super(props);
    }

    @Override
    protected MapCodec<? extends FaceAttachedHorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected ITextComponent status(AreaMonitorBlockEntity be) {
        if (!(be instanceof AreaSensorBlockEntity s)) return super.status(be);
        return new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.area_sensor.status", s.radius(), RadiationManager.fmtRate(s.rate()),
                RadiationManager.fmtRate(s.average()), RadiationManager.fmtRate(s.peak()), RadiationManager.fmtRate(s.threshold()));
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(BlockPos pos, IBlockState state) {
        return new AreaSensorBlockEntity(pos, state);
    }
}
