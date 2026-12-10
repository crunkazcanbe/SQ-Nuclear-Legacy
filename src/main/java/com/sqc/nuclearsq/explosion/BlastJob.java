package com.sqc.nuclearsq.explosion;

import com.sqc.nuclearsq.compat.dfu.MapCodec;

import net.minecraft.world.WorldServer;

public interface BlastJob {
    record Type<T extends BlastJob>(String id, MapCodec<T> codec) {}

    Type<?> type();

    boolean tick(WorldServer world, BlastJobs.Budget budget);

    default boolean changesBlocks() {
        return true;
    }

    default void onStopping(WorldServer world) {}
}
