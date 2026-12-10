package com.sqc.nuclearsq.client;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.util.math.AxisAlignedBB;

public final class PanelCull {
    private PanelCull() {}

    public static final double MAX_DIST = 64;

    public static boolean skip(World world, BlockPos pos, AxisAlignedBB box) {
        if (world == null) return false;
        if (com.sqc.nuclearsq.NuclearClientConfig.cameraDistSq(pos) > MAX_DIST * MAX_DIST) return true;
        return !OcclusionCull.visible(world, pos, box);
    }
}
