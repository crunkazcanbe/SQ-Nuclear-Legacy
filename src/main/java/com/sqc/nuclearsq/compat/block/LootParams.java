package com.sqc.nuclearsq.compat.block;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;

/** 1.21 LootParams.Builder: what getDrops may look at */
public record LootParams(IBlockAccess level, BlockPos pos, EntityPlayer player) {
    /** params.getOptionalParameter(LootContextParams.X) */
    public Object getOptionalParameter(Object key) {
        if (key == LootContextParams.BLOCK_ENTITY) return level == null || pos == null ? null : level.getTileEntity(pos);
        if (key == LootContextParams.THIS_ENTITY) return player;
        if (key == LootContextParams.ORIGIN) return pos == null ? null : new net.minecraft.util.math.Vec3d(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        if (key == LootContextParams.BLOCK_STATE) return level == null || pos == null ? null : level.getBlockState(pos);
        return null;
    }
    public net.minecraft.world.World getLevel() { return level instanceof net.minecraft.world.World w ? w : null; }
}
