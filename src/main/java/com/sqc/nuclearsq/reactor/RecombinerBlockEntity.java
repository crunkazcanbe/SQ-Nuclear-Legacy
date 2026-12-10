package com.sqc.nuclearsq.reactor;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import com.sqc.nuclearsq.registry.ReactorRegistry;

import net.minecraft.util.math.BlockPos;
import com.sqc.nuclearsq.compat.reg.ResourceKey;
import net.minecraft.world.WorldServer;
import net.minecraft.world.World;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.state.IBlockState;

public class RecombinerBlockEntity extends com.sqc.nuclearsq.compat.block.SqBlockEntity {
    /** 1.12 loads tile entities with an empty constructor */
    public RecombinerBlockEntity() { this(BlockPos.ORIGIN, null); }

    private static final Map<Integer, Set<Long>> ACTIVE = new ConcurrentHashMap<>();

    public RecombinerBlockEntity(BlockPos pos, IBlockState state) {
        super(ReactorRegistry.RECOMBINER_BE.get(), pos, state);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        register(world, pos);
    }

    public static void register(World world, BlockPos pos) {
        if (world instanceof WorldServer sl) ACTIVE.computeIfAbsent(sl.provider.getDimension(), k -> ConcurrentHashMap.newKeySet()).add(pos.toLong());
    }

    @Override
    public void setRemoved() {
        if (world instanceof WorldServer sl) {
            Set<Long> set = ACTIVE.get(sl.provider.getDimension());
            if (set != null) set.remove(pos.toLong());
        }
        super.setRemoved();
    }

    public static int count(WorldServer world, BlockPos center, int range) {
        Set<Long> set = ACTIVE.get(world.provider.getDimension());
        if (set == null) return 0;
        int n = 0;
        for (long l : set) {
            BlockPos p = BlockPos.fromLong(l);
            if (Math.abs(p.getX() - center.getX()) <= range && Math.abs(p.getY() - center.getY()) <= range
                    && Math.abs(p.getZ() - center.getZ()) <= range) n++;
        }
        return n;
    }
}
