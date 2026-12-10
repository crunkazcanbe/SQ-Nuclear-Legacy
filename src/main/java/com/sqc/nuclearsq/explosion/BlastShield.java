package com.sqc.nuclearsq.explosion;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import it.unimi.dsi.fastutil.longs.Long2BooleanOpenHashMap;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.Explosion;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.ExplosionEvent;

public final class BlastShield {
    private BlastShield() {}

    private static final Map<String, Long2BooleanOpenHashMap> CACHE = new HashMap<>();

    public static boolean blocked(WorldServer lv, BlockPos center, int cx, int cz) {
        Long2BooleanOpenHashMap m = CACHE.computeIfAbsent(lv.provider.getDimension() + "|" + center.toLong(), k -> new Long2BooleanOpenHashMap());
        long key = ChunkPos.asLong(cx, cz);
        if (m.containsKey(key)) return m.get(key);
        BlockPos p = new BlockPos((cx << 4) + 8, MathHelper.clamp(center.getY(), com.sqc.nuclearsq.compat.M12.getMinBuildHeight(lv), com.sqc.nuclearsq.compat.M12.getMaxBuildHeight(lv) - 1), (cz << 4) + 8);
        Explosion ex = new Explosion(lv, null, center.getX() + 0.5, center.getY() + 0.5, center.getZ() + 0.5, 16f, false, true);
        ex.getAffectedBlockPositions().add(p);
        MinecraftForge.EVENT_BUS.post(new ExplosionEvent.Detonate(lv, ex, new ArrayList<>()));
        boolean blocked = !ex.getAffectedBlockPositions().contains(p);
        m.put(key, blocked);
        return blocked;
    }

    static void clear() {
        CACHE.clear();
    }
}
