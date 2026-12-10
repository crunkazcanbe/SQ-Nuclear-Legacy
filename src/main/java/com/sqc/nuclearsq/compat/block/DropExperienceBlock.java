package com.sqc.nuclearsq.compat.block;

import com.sqc.nuclearsq.compat.reg.BlockProps;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;

import java.util.Random;

/** 1.21 DropExperienceBlock: an ore that drops xp when broken without silk touch */
public class DropExperienceBlock extends SqBlock {
    private final IntProvider xp;
    public DropExperienceBlock(IntProvider xp, BlockProps p) { super(p); this.xp = xp; }
    @Override
    public int getExpDrop(IBlockState state, IBlockAccess world, BlockPos pos, int fortune) {
        Random r = world instanceof net.minecraft.world.World ? ((net.minecraft.world.World) world).rand : new Random();
        return xp.sample(r);
    }
}
