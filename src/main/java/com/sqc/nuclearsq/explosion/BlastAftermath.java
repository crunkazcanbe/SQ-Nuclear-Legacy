package com.sqc.nuclearsq.explosion;
import com.sqc.nuclearsq.compat.reg.BuiltInRegistries;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

import com.sqc.nuclearsq.compat.dfu.Codec;
import com.sqc.nuclearsq.compat.dfu.MapCodec;
import com.sqc.nuclearsq.compat.dfu.RecordCodecBuilder;

import net.minecraft.util.math.BlockPos;
import com.sqc.nuclearsq.compat.SectionPos;
import com.sqc.nuclearsq.compat.Particles.ParticleTypes;
import net.minecraft.world.WorldServer;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import com.sqc.nuclearsq.compat.tags.BlockTags;
import java.util.Random;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.block.state.IBlockState;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraft.util.math.Vec3d;
import com.sqc.nuclearsq.compat.tags.Tags;

public final class BlastAftermath {
    private BlastAftermath() {}

    private static final Predicate<IBlockState> FRAGILE = st -> com.sqc.nuclearsq.compat.M12.is(st, Tags.Blocks.GLASS_BLOCKS) || com.sqc.nuclearsq.compat.M12.is(st, Tags.Blocks.GLASS_PANES)
            || com.sqc.nuclearsq.compat.M12.is(st, BlockTags.LEAVES);
    private static final float SHATTER_NEAR = 0.95f, SHATTER_FAR = 0.15f, LEAVES_SHARE = 0.7f;
    private static final int SHATTER_DOWN = 16, SHATTER_UP = 48;
    private static final int EFFECTS_PER_SECTION = 6;
    static final long SHATTER_BUDGET_NS = 3_000_000L;
    private static final int SHATTER_FLAGS = 3 | 0;
    private static final int LEAF_FLAGS = 2 | 0;

    static final class ShatterJob implements BlastJob {
        static final MapCodec<ShatterJob> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                com.sqc.nuclearsq.compat.dfu.McCodecs.BLOCK_POS.fieldOf("center").forGetter(j -> j.center),
                Codec.INT.fieldOf("radius").forGetter(j -> j.radius),
                Codec.INT.fieldOf("range").forGetter(j -> j.range),
                Codec.INT.fieldOf("index").forGetter(j -> j.index),
                Codec.INT.fieldOf("age").forGetter(j -> j.age)
        ).apply(i, ShatterJob::new));
        static final Type<ShatterJob> TYPE = new Type<>("shatter", CODEC);

        final BlockPos center;
        final int radius, range;
        final long[][] sections;
        int index, age;

        ShatterJob(BlockPos center, int radius, int range, int index, int age) {
            this.center = center;
            this.radius = radius;
            this.range = range;
            this.sections = ringSections(center, radius, range);
            this.index = Math.min(index, sections.length);
            this.age = age;
        }

        @Override
        public Type<?> type() { return TYPE; }

        @Override
        public boolean tick(WorldServer world, BlastJobs.Budget budget) {
            if (budget.shatterStopped) return false;
            tickShatter(world, this, budget);
            return index >= sections.length;
        }
    }

    private static long[][] ringSections(BlockPos c, int r, int range) {
        List<long[]> out = new ArrayList<>();
        long r2 = (long) range * range;
        for (int sx = (c.getX() - range) >> 4; sx <= (c.getX() + range) >> 4; sx++)
            for (int sz = (c.getZ() - range) >> 4; sz <= (c.getZ() + range) >> 4; sz++) {
                long nx = gap(c.getX(), sx), nz = gap(c.getZ(), sz);
                long near2 = nx * nx + nz * nz;
                if (near2 > r2) continue;
                long fx = Math.max(Math.abs((sx << 4) - c.getX()), Math.abs((sx << 4) + 15 - c.getX()));
                long fz = Math.max(Math.abs((sz << 4) - c.getZ()), Math.abs((sz << 4) + 15 - c.getZ()));
                if (fx * fx + fz * fz < (long) r * r) continue;
                for (int sy = (c.getY() - SHATTER_DOWN) >> 4; sy <= (c.getY() + SHATTER_UP) >> 4; sy++)
                    out.add(new long[]{SectionPos.asLong(sx, sy, sz), (long) Math.sqrt(near2)});
            }
        out.sort(Comparator.comparingLong(a -> a[1]));
        return out.toArray(long[][]::new);
    }

    private static long gap(int v, int s) {
        int lo = s << 4, hi = lo + 15;
        return v < lo ? lo - v : (v > hi ? v - hi : 0);
    }

    private static final Predicate<IBlockState> LOOSE = st -> com.sqc.nuclearsq.compat.M12.is(st, BlockTags.MINEABLE_WITH_AXE) || com.sqc.nuclearsq.compat.M12.is(st, BlockTags.LEAVES)
            || com.sqc.nuclearsq.compat.M12.is(st, BlockTags.WOOL) || com.sqc.nuclearsq.compat.M12.is(st, BlockTags.WOOL_CARPETS) || com.sqc.nuclearsq.compat.M12.is(st, BlockTags.STAIRS) || com.sqc.nuclearsq.compat.M12.is(st, BlockTags.SLABS)
            || com.sqc.nuclearsq.compat.M12.is(st, BlockTags.WALLS) || com.sqc.nuclearsq.compat.M12.is(st, BlockTags.DOORS) || com.sqc.nuclearsq.compat.M12.is(st, BlockTags.TRAPDOORS) || com.sqc.nuclearsq.compat.M12.is(st, BlockTags.STONE_BRICKS)
            || com.sqc.nuclearsq.compat.M12.is(st, Tags.Blocks.COBBLESTONES) || com.sqc.nuclearsq.compat.M12.is(st, Tags.Blocks.GLASS_BLOCKS) || com.sqc.nuclearsq.compat.M12.is(st, Tags.Blocks.GLASS_PANES)
            || com.sqc.nuclearsq.compat.M12.is(st, Tags.Blocks.CONCRETES) || st.getBlock() == Blocks.BRICK_BLOCK || st.getBlock() == Blocks.SNOW_LAYER;
    static final double FLATTEN_REACH = 1.35;
    private static final int FLATTEN_DEPTH = 64;
    private static final int FLATTEN_STUMP = 10;
    static final long FLATTEN_BUDGET_NS = 6_000_000L;
    private static final int FLATTEN_FLAGS = 2 | 0 | 16;

    static final class FlattenJob implements BlastJob {
        static final MapCodec<FlattenJob> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                com.sqc.nuclearsq.compat.dfu.McCodecs.BLOCK_POS.fieldOf("center").forGetter(j -> j.center),
                Codec.INT.fieldOf("radius").forGetter(j -> j.radius),
                Codec.INT.fieldOf("range").forGetter(j -> j.range),
                Codec.INT.fieldOf("index").forGetter(j -> j.index),
                Codec.INT.fieldOf("age").forGetter(j -> j.age)
        ).apply(i, FlattenJob::new));
        static final Type<FlattenJob> TYPE = new Type<>("flatten", CODEC);

        final BlockPos center;
        final int radius, range;
        final long[][] chunks;
        int index, age;

        FlattenJob(BlockPos center, int radius, int range, int index, int age) {
            this.center = center;
            this.radius = radius;
            this.range = range;
            this.chunks = ringChunks(center, radius, range);
            this.index = Math.min(index, chunks.length);
            this.age = age;
        }

        @Override
        public Type<?> type() { return TYPE; }

        @Override
        public boolean tick(WorldServer world, BlastJobs.Budget budget) {
            if (budget.flattenStopped) return false;
            tickFlatten(world, this, budget);
            return index >= chunks.length;
        }
    }

    private static long[][] ringChunks(BlockPos c, int r, int range) {
        List<long[]> out = new ArrayList<>();
        for (int sx = (c.getX() - range) >> 4; sx <= (c.getX() + range) >> 4; sx++)
            for (int sz = (c.getZ() - range) >> 4; sz <= (c.getZ() + range) >> 4; sz++) {
                long nx = gap(c.getX(), sx), nz = gap(c.getZ(), sz);
                if (nx * nx + nz * nz <= (long) range * range)
                    out.add(new long[]{ChunkPos.asLong(sx, sz), (long) Math.sqrt(nx * nx + nz * nz)});
            }
        out.sort(Comparator.comparingLong(a -> a[1]));
        return out.toArray(long[][]::new);
    }

    private static void tickFlatten(WorldServer lv, FlattenJob job, BlastJobs.Budget budget) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        long deadline = budget.flattenDeadline();
        job.age++;
        double front = job.age * NuclearExplosion.SHOCK_SPEED;
        Random rnd = lv.rand;
        int cx = job.center.getX(), cz = job.center.getZ();
        int[] found = new int[FLATTEN_DEPTH + 1];
        while (job.index < job.chunks.length && job.chunks[job.index][1] <= front) {
            if (System.nanoTime() > deadline) {
                budget.flattenStopped = true;
                return;
            }
            long cp = job.chunks[job.index++][0];
            int sx = ((int) (cp)), sz = ((int) ((cp) >>> 32));
            if (!com.sqc.nuclearsq.compat.Vecs.hasChunk(lv, sx, sz) || BlastShield.blocked(lv, job.center, sx, sz)) continue;
            Chunk chunk = lv.getChunk(sx, sz);
            int effects = 0;
            for (int i = 0; i < 256; i++) {
                int x = (sx << 4) + (i & 15), z = (sz << 4) + (i >> 4);
                double d = Math.sqrt((double) (x - cx) * (x - cx) + (double) (z - cz) * (z - cz));
                if (d <= job.radius || d > job.range) continue;
                int top = com.sqc.nuclearsq.compat.M12.surface(chunk, x, z);
                int bottom = Math.max(com.sqc.nuclearsq.compat.M12.getMinBuildHeight(lv), top - FLATTEN_DEPTH), n = 0, y = top;
                for (; y >= bottom; y--) {
                    IBlockState st = chunk.getBlockState(p.setPos(x, y, z));
                    if (st.getMaterial().equals(net.minecraft.block.material.Material.AIR)) continue;
                    if (!LOOSE.test(st) && !com.sqc.nuclearsq.compat.M12.getCollisionShape(st, lv, p).isEmpty()) break;
                    if (!st.getMaterial().isLiquid() && st.getBlockHardness(lv, p) >= 0
                            && !BuiltInRegistries.BLOCK.getKey(st.getBlock()).getNamespace().equals(com.sqc.nuclearsq.NuclearSQ.MODID))
                        found[n++] = y;
                }
                double f = (d - job.radius) / Math.max(1, job.range - job.radius);
                int keep = y + (f < 0.5 ? 0 : rnd.nextInt(1 + (int) ((f - 0.5) * 2 * FLATTEN_STUMP)));
                for (int k = 0; k < n && found[k] > keep; k++) {
                    IBlockState st = chunk.getBlockState(p.setPos(x, found[k], z));
                    if (effects < EFFECTS_PER_SECTION && rnd.nextInt(8) == 0 && !com.sqc.nuclearsq.compat.M12.getCollisionShape(st, lv, p).isEmpty()) {
                        lv.playEvent(2001, p, net.minecraft.block.Block.getStateId(st));
                        effects++;
                    }
                    if (com.sqc.nuclearsq.compat.M12.hasBlockEntity(st)) com.sqc.nuclearsq.compat.M12.tryClear(lv.getTileEntity(p));
                    com.sqc.nuclearsq.compat.block.ExtraStates.set(lv, p, Blocks.AIR.getDefaultState(), FLATTEN_FLAGS);
                }
            }
        }
    }

    private static final float[] GLOW_CORE = {0.07f, 0.07f, 0.03f, 0.01f};
    private static final IBlockState[] GLOW_BLOCKS = {
            // 1.12 has no tuff/basalt: andesite and cobblestone stand in for the cooled rock rings
            Blocks.MAGMA.getDefaultState(), Blocks.STONE.getDefaultState().withProperty(net.minecraft.block.BlockStone.VARIANT, net.minecraft.block.BlockStone.EnumType.ANDESITE),
            Blocks.COBBLESTONE.getDefaultState(), Blocks.OBSIDIAN.getDefaultState(),
    };
    public static boolean glowEveryColumnForTests = false;
    private static final int GLOW_COLUMNS_PER_TICK = 800;
    static final long GLOW_BUDGET_NS = 2_000_000L;
    static final int SMOKE_TICKS = 1800;
    private static final float SMOKE_RATE = 0.8f;

    static final class GlowJob implements BlastJob {
        static final MapCodec<GlowJob> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                com.sqc.nuclearsq.compat.dfu.McCodecs.BLOCK_POS.fieldOf("center").forGetter(j -> j.center),
                Codec.INT.fieldOf("radius").forGetter(j -> j.radius),
                Codec.INT.fieldOf("index").forGetter(j -> j.index),
                Codec.INT.fieldOf("age").forGetter(j -> j.age)
        ).apply(i, GlowJob::new));
        static final Type<GlowJob> TYPE = new Type<>("glow", CODEC);

        final BlockPos center;
        final int radius, seed, reach, side;
        int index, age;

        GlowJob(BlockPos center, int radius, int index, int age) {
            this.center = center;
            this.radius = radius;
            this.seed = NuclearExplosion.craterSeed(center);
            this.reach = (int) Math.ceil(radius * NuclearExplosion.RIM_WIDTH * 1.12) + 1;
            this.side = 2 * reach + 1;
            this.index = index;
            this.age = age;
        }

        boolean converted() { return index >= side * side; }

        @Override
        public Type<?> type() { return TYPE; }

        @Override
        public boolean changesBlocks() { return !converted(); }

        @Override
        public boolean tick(WorldServer world, BlastJobs.Budget budget) {
            if (!converted()) {
                convert(world, this, budget.glowDeadline());
                return false;
            }
            if (age++ < SMOKE_TICKS) {
                smoke(world, this);
                return false;
            }
            return true;
        }
    }

    static void shatter(WorldServer world, Vec3d c, int radius, int range) {
        if (range <= radius) return;
        BlastJobs.add(world, new ShatterJob(com.sqc.nuclearsq.compat.Vecs.containing(c), radius, range, 0, 0));
    }

    static void flatten(WorldServer world, Vec3d c, int radius, int range) {
        if (range <= radius) return;
        BlastJobs.add(world, new FlattenJob(com.sqc.nuclearsq.compat.Vecs.containing(c), radius, range, 0, 0));
    }

    static void glow(WorldServer world, BlockPos center, int radius) {
        BlastJobs.add(world, new GlowJob(center, radius, 0, 0));
    }

    private static void tickShatter(WorldServer lv, ShatterJob job, BlastJobs.Budget budget) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        long deadline = budget.shatterDeadline();
        job.age++;
        double front = job.age * NuclearExplosion.SHOCK_SPEED;
        Random rnd = lv.rand;
        int cx = job.center.getX(), cz = job.center.getZ();
        while (job.index < job.sections.length && job.sections[job.index][1] <= front) {
            if (System.nanoTime() > deadline) {
                budget.shatterStopped = true;
                return;
            }
            long sp = job.sections[job.index++][0];
            int sx = SectionPos.x(sp), sy = SectionPos.y(sp), sz = SectionPos.z(sp);
            if (sy < 0 || sy >= 16 || !com.sqc.nuclearsq.compat.Vecs.hasChunk(lv, sx, sz) || BlastShield.blocked(lv, job.center, sx, sz)) continue;
            Chunk chunk = lv.getChunk(sx, sz);
            ExtendedBlockStorage sec = chunk.getBlockStorageArray()[sy];
            if (sec == Chunk.NULL_BLOCK_STORAGE || sec.isEmpty()) continue;
            int effects = 0;
            for (int i = 0; i < 4096; i++) {
                int lx = i & 15, lz = (i >> 4) & 15, ly = i >> 8;
                IBlockState st = sec.get(lx, ly, lz);
                if (st.getMaterial().equals(net.minecraft.block.material.Material.AIR) || !FRAGILE.test(st)) continue;
                int x = (sx << 4) + lx, z = (sz << 4) + lz;
                double d = Math.sqrt((double) (x - cx) * (x - cx) + (double) (z - cz) * (z - cz));
                if (d > job.range) continue;
                double f = Math.max(0.0, (d - job.radius) / (job.range - job.radius));
                boolean leaves = com.sqc.nuclearsq.compat.M12.is(st, BlockTags.LEAVES);
                float chance = (float) (SHATTER_NEAR + (SHATTER_FAR - SHATTER_NEAR) * f) * (leaves ? LEAVES_SHARE : 1f);
                if (rnd.nextFloat() >= chance) continue;
                p.setPos(x, (sy << 4) + ly, z);
                if (effects < EFFECTS_PER_SECTION) {
                    lv.playEvent(2001, p, net.minecraft.block.Block.getStateId(st));
                    effects++;
                }
                com.sqc.nuclearsq.compat.block.ExtraStates.set(lv, p, Blocks.AIR.getDefaultState(), leaves ? LEAF_FLAGS : SHATTER_FLAGS);
            }
            if (effects > 0) lv.playSound(null, p, SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.BLOCKS, 1.5f, 0.8f + rnd.nextFloat() * 0.4f);
        }
    }

    private static BlockPos craterFloor(WorldServer lv, GlowJob job, int x, int z) {
        if (!com.sqc.nuclearsq.compat.Vecs.hasChunk(lv, x >> 4, z >> 4) || BlastShield.blocked(lv, job.center, x >> 4, z >> 4)) return null;
        int cy = job.center.getY(), bottom = Math.max(com.sqc.nuclearsq.compat.M12.getMinBuildHeight(lv), cy - job.radius - 2);
        int top = Math.min(com.sqc.nuclearsq.compat.M12.surface(lv, x, z) - 1,
                cy + (int) Math.ceil(job.radius * NuclearExplosion.RIM_DEPTH * 1.25) + 1);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, top, z);
        while (top >= bottom && lv.getBlockState(p.setPos(x, top, z)).getMaterial().equals(net.minecraft.block.material.Material.AIR)) top--;
        if (top < bottom) return null;
        int dx = x - job.center.getX(), dz = z - job.center.getZ();
        if (!NuclearExplosion.inCrater(job.radius, job.seed, x, z, dx, top + 1 - cy, dz, 0)) return null;
        return new BlockPos(x, top, z);
    }

    private static void convert(WorldServer lv, GlowJob job, long deadline) {
        Random rnd = lv.rand;
        int total = job.side * job.side;
        double rim = job.radius * NuclearExplosion.RIM_WIDTH;
        long reach2 = (long) job.reach * job.reach;
        for (int n = 0; n < GLOW_COLUMNS_PER_TICK && job.index < total; n++, job.index++) {
            if ((n & 31) == 31 && System.nanoTime() > deadline) return;
            int dx = job.index / job.side - job.reach, dz = job.index % job.side - job.reach;
            long h2 = (long) dx * dx + (long) dz * dz;
            if (h2 > reach2) continue;
            BlockPos p = craterFloor(lv, job, job.center.getX() + dx, job.center.getZ() + dz);
            if (p == null) continue;
            IBlockState st = lv.getBlockState(p);
            if (st.getMaterial().equals(net.minecraft.block.material.Material.AIR) || com.sqc.nuclearsq.compat.M12.hasBlockEntity(st) || !!st.getMaterial().isLiquid() || st.getBlockHardness(lv, p) < 0) continue;
            double f = Math.sqrt(h2) / rim;
            float k = f < 0.5 ? 1f : (float) Math.max(0.2, 1.0 - (f - 0.5) * 1.6);
            float roll = glowEveryColumnForTests ? 0f : rnd.nextFloat();
            for (int i = 0; i < GLOW_BLOCKS.length; i++) {
                roll -= GLOW_CORE[i] * k;
                if (roll < 0) {
                    com.sqc.nuclearsq.compat.block.ExtraStates.set(lv, p, GLOW_BLOCKS[i], 2);
                    break;
                }
            }
        }
    }

    private static void smoke(WorldServer lv, GlowJob job) {
        Random rnd = lv.rand;
        float left = 1f - job.age / (float) SMOKE_TICKS;
        float area = Math.min(4f, (job.radius / (float) NuclearExplosion.BASE_RADIUS) * (job.radius / (float) NuclearExplosion.BASE_RADIUS));
        float rate = SMOKE_RATE * left * left * Math.max(0.2f, area);
        int n = (int) rate + (rnd.nextFloat() < rate - (int) rate ? 1 : 0);
        for (int k = 0; k < n; k++) {
            double a = rnd.nextDouble() * Math.PI * 2, d = job.radius * 0.9 * Math.sqrt(rnd.nextDouble());
            BlockPos p = craterFloor(lv, job, job.center.getX() + (int) Math.round(Math.cos(a) * d), job.center.getZ() + (int) Math.round(Math.sin(a) * d));
            if (p == null) continue;
            Vec3d at = new Vec3d(p.getX() + 0.5, p.getY() + 1.1, p.getZ() + 0.5);
            NuclearExplosion.sendFar(lv, ParticleTypes.CAMPFIRE_COSY_SMOKE, at, 1, 0.3, 0.1, 0.3);
            if (rnd.nextInt(4) == 0) NuclearExplosion.sendFar(lv, ParticleTypes.LARGE_SMOKE, at, 2, 0.4, 0.2, 0.4);
        }
    }
}
