package com.sqc.nuclearsq.explosion;

import com.sqc.nuclearsq.compat.dfu.Codec;
import com.sqc.nuclearsq.compat.dfu.MapCodec;
import com.sqc.nuclearsq.compat.dfu.RecordCodecBuilder;
import com.sqc.nuclearsq.registry.CatalogRegistry;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.WorldServer;
import net.minecraft.util.math.MathHelper;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.util.math.Vec3d;

public final class FalloutScatterJob implements BlastJob {
    static final int PER_TICK = 150;

    public static final MapCodec<FalloutScatterJob> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            com.sqc.nuclearsq.compat.dfu.McCodecs.VEC3.fieldOf("center").forGetter(j -> j.center),
            Codec.INT.fieldOf("inner").forGetter(j -> j.inner),
            Codec.INT.fieldOf("range").forGetter(j -> j.range),
            Codec.INT.fieldOf("count").forGetter(j -> j.count),
            Codec.INT.fieldOf("placed").forGetter(j -> j.placed),
            Codec.INT.fieldOf("tries").forGetter(j -> j.tries)
    ).apply(i, FalloutScatterJob::new));
    public static final Type<FalloutScatterJob> TYPE = new Type<>("fallout", CODEC);

    private final Vec3d center;
    private final int inner, range, count;
    private int placed, tries;

    public FalloutScatterJob(Vec3d center, int inner, int range, int count) {
        this(center, inner, range, count, 0, 0);
    }

    private FalloutScatterJob(Vec3d center, int inner, int range, int count, int placed, int tries) {
        this.center = center;
        this.inner = inner;
        this.range = range;
        this.count = count;
        this.placed = placed;
        this.tries = tries;
    }

    @Override
    public Type<?> type() {
        return TYPE;
    }

    private boolean done() {
        return placed >= count || tries >= count * 4;
    }

    @Override
    public boolean tick(WorldServer lv, BlastJobs.Budget budget) {
        if (budget.fallout <= 0) return false;
        Random r = lv.rand;
        for (int n = 0; n < budget.fallout * 4 && placed < count && tries < count * 4; n++, tries++) {
            double a = r.nextDouble() * Math.PI * 2;
            double d = inner + Math.sqrt(r.nextDouble()) * (range - inner);
            int x = MathHelper.floor(center.x + Math.cos(a) * d), z = MathHelper.floor(center.z + Math.sin(a) * d);
            if (!lv.isBlockLoaded(new BlockPos(x, com.sqc.nuclearsq.compat.M12.getMinBuildHeight(lv), z))) continue;
            BlockPos p = new BlockPos(x, com.sqc.nuclearsq.compat.M12.surface(lv, x, z), z);
            BlockPos below = p.down();
            if (!com.sqc.nuclearsq.compat.M12.canBeReplaced(lv.getBlockState(p)) || lv.getBlockState(p).getMaterial().isLiquid()) continue;
            if (!lv.getBlockState(below).isSideSolid(lv, below, EnumFacing.UP)) continue;
            com.sqc.nuclearsq.compat.block.ExtraStates.set(lv, p, CatalogRegistry.FALLOUT.get().getDefaultState(), 2);
            placed++;
            if (--budget.fallout <= 0) break;
        }
        return done();
    }
}
