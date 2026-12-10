package com.sqc.nuclearsq.compat.block;

import net.minecraft.world.World;

/** 1.21 Item.TooltipContext */
public final class TooltipContext {
    private final World world;
    public TooltipContext(World w) { world = w; }
    public World level() { return world; }
    public static final TooltipContext EMPTY = new TooltipContext(null);
}
