package com.sqc.nuclearsq.explosion;

import com.sqc.nuclearsq.compat.dfu.Codec;
import com.sqc.nuclearsq.compat.dfu.MapCodec;
import com.sqc.nuclearsq.compat.dfu.RecordCodecBuilder;
import com.sqc.nuclearsq.NuclearConfig;
import com.sqc.nuclearsq.registry.CatalogRegistry;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraft.util.math.MathHelper;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.Vec3d;

public final class AshFall {
    private AshFall() {}

    private static final int DELAY = 420, DURATION = 1000;
    static final int PER_TICK = 160;

    static final class Job implements BlastJob {
        static final MapCodec<Job> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                com.sqc.nuclearsq.compat.dfu.McCodecs.VEC3.fieldOf("center").forGetter(j -> j.center),
                Codec.INT.fieldOf("inner").forGetter(j -> j.inner),
                Codec.INT.fieldOf("range").forGetter(j -> j.range),
                Codec.INT.fieldOf("age").forGetter(j -> j.age)
        ).apply(i, Job::new));
        static final Type<Job> TYPE = new Type<>("ash", CODEC);

        final Vec3d center;
        final int inner, range;
        int age;

        Job(Vec3d center, int inner, int range, int age) {
            this.center = center; this.inner = inner; this.range = range; this.age = age;
        }

        @Override
        public Type<?> type() { return TYPE; }

        @Override
        public boolean changesBlocks() { return false; }

        @Override
        public boolean tick(WorldServer world, BlastJobs.Budget budget) {
            if (++age > DELAY + DURATION) return true;
            if (age < DELAY || budget.ash <= 0) return false;
            float ramp = Math.min(1f, (age - DELAY) / 200f);
            int n = Math.max(1, Math.round(budget.ash * ramp));
            budget.ash -= n;
            for (int k = 0; k < n; k++) drop(world, this);
            return false;
        }
    }

    public static void start(WorldServer world, Vec3d center, int craterRadius) {
        if (!NuclearConfig.ASH_LAYER.get()) return;
        int inner = (int) Math.round(craterRadius * NuclearExplosion.RIM_WIDTH) + 2;
        BlastJobs.add(world, new Job(center, inner, Math.max(inner + 40, (int) Math.round(craterRadius * 3.4)), 0));
    }

    private static void drop(WorldServer lv, Job job) {
        Random r = lv.rand;
        double a = r.nextDouble() * Math.PI * 2;
        double f = Math.pow(r.nextDouble(), 1.3);
        double d = job.inner + f * (job.range - job.inner);
        int x = MathHelper.floor(job.center.x + Math.cos(a) * d), z = MathHelper.floor(job.center.z + Math.sin(a) * d);
        if (!lv.isBlockLoaded(new BlockPos(x, com.sqc.nuclearsq.compat.M12.getMinBuildHeight(lv), z))) return;
        int maxLayers = f < 0.3 ? 3 : (f < 0.65 ? 2 : 1);
        BlockPos p = new BlockPos(x, com.sqc.nuclearsq.compat.M12.surface(lv, x, z), z);
        Block ash = CatalogRegistry.ASH.get();
        IBlockState here = lv.getBlockState(p);
        if (here.getBlock() == ash) {
            int layers = here.getValue(AshLayerBlock.LAYERS);
            if (layers < maxLayers) com.sqc.nuclearsq.compat.block.ExtraStates.set(lv, p, here.withProperty(AshLayerBlock.LAYERS, layers + 1), 2);
            return;
        }
        if (!com.sqc.nuclearsq.compat.M12.canBeReplaced(here) || lv.getBlockState(p).getMaterial().isLiquid() || here.getMaterial().isLiquid()) return;
        IBlockState state = ash.getDefaultState();
        if (!state.getBlock().canPlaceBlockAt(lv, p)) return;
        com.sqc.nuclearsq.compat.block.ExtraStates.set(lv, p, state, 2);
    }
}
