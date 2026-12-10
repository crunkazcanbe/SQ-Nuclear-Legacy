package com.sqc.nuclearsq.compat;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.util.math.BlockPos;

import java.util.Optional;
import java.util.UUID;

/** 1.21 NbtUtils on 1.12 NBTUtil */
public final class NbtUtils {
    private NbtUtils() {}
    public static NBTTagCompound writeBlockPos(BlockPos p) { return NBTUtil.createPosTag(p); }
    public static Optional<BlockPos> readBlockPos(NBTTagCompound tag, String key) {
        return tag.hasKey(key, 10) ? Optional.of(NBTUtil.getPosFromTag(tag.getCompoundTag(key))) : tag.hasKey(key, 4) ? Optional.of(BlockPos.fromLong(tag.getLong(key))) : Optional.empty();
    }
    public static BlockPos readBlockPos(NBTTagCompound tag) { return NBTUtil.getPosFromTag(tag); }
    public static NBTTagCompound writeBlockState(IBlockState s) { return NBTUtil.writeBlockState(new NBTTagCompound(), s); }
    public static IBlockState readBlockState(Object lookup, NBTTagCompound tag) { return NBTUtil.readBlockState(tag); }
    public static IBlockState readBlockState(NBTTagCompound tag) { return NBTUtil.readBlockState(tag); }
    public static NBTTagCompound createUUID(UUID u) { return NBTUtil.createUUIDTag(u); }
    public static UUID loadUUID(NBTTagCompound t) { return NBTUtil.getUUIDFromTag(t); }
}
