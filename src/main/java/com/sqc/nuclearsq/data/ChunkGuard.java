package com.sqc.nuclearsq.data;

import java.util.Collection;
import java.util.function.Predicate;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class ChunkGuard {
    private ChunkGuard() {}

    private static volatile Predicate<BlockPos> hidden;

    public static void hide(Predicate<BlockPos> unloaded) {
        hidden = unloaded;
    }

    public static void clear() {
        hidden = null;
    }

    public static boolean loaded(World world, BlockPos pos) {
        Predicate<BlockPos> h = hidden;
        if (h != null && h.test(pos)) return false;
        return world.isBlockLoaded(pos);
    }

    public static boolean allLoaded(World world, Collection<BlockPos> positions) {
        for (BlockPos p : positions) if (!loaded(world, p)) return false;
        return true;
    }
}
