package com.sqc.nuclearsq.spent;

import com.sqc.nuclearsq.registry.SpentFuelRegistry;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.util.math.BlockPos;
import net.minecraft.block.state.IBlockState;

public class LargeCastorBlockEntity extends CastorCaskBlockEntity {
    public static final int SLOTS = 36;

    public LargeCastorBlockEntity(BlockPos pos, IBlockState state) {
        super(SpentFuelRegistry.LARGE_CASTOR_BE.get(), pos, state, SLOTS);
    }

    @Override
    protected List<BlockPos> cells() {
        List<BlockPos> l = new ArrayList<>(LargeCastorBlock.PARTS);
        for (int p = 0; p < LargeCastorBlock.PARTS; p++) {
            l.add(pos.add(LargeCastorBlock.dx(p), LargeCastorBlock.dy(p), LargeCastorBlock.dz(p)));
        }
        return l;
    }
}
