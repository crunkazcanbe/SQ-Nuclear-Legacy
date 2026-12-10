package com.sqc.nuclearsq.explosion;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;

import com.sqc.nuclearsq.compat.dfu.Codec;
import com.sqc.nuclearsq.compat.dfu.MapCodec;
import com.sqc.nuclearsq.compat.dfu.RecordCodecBuilder;
import com.sqc.nuclearsq.NuclearConfig;
import com.sqc.nuclearsq.explosion.bomb.FallingBombEntity;
import com.sqc.nuclearsq.network.ExplosionFlashPayload;
import com.sqc.nuclearsq.network.MushroomCloudPayload;
import com.sqc.nuclearsq.radiation.RadiationManager;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import com.sqc.nuclearsq.compat.SectionPos;
import com.sqc.nuclearsq.compat.Particles;
import com.sqc.nuclearsq.compat.Particles.ParticleTypes;
import net.minecraft.network.play.server.SPacketChunkData;
import net.minecraft.server.management.PlayerChunkMapEntry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.MathHelper;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EntityHanging;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.block.state.IBlockState;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.common.MinecraftForge;
import com.sqc.nuclearsq.compat.net.PacketDistributor;
import net.minecraftforge.fml.common.FMLCommonHandler;

public final class NuclearExplosion {
    private NuclearExplosion() {}

    private static final org.apache.logging.log4j.Logger LOGGER = com.sqc.nuclearsq.NuclearSQ.LOG;

    public static final int BASE_RADIUS = 50;
    public static final int MAX_RADIUS = 320;
    public static final double SHOCK_SPEED = 8.0;
    public static final double C_CRATER = 35, C_LIGHT = 75, C_FALLOUT = 150;
    public static final int STEAM_RADIUS = 12;
    private static final double STEAM_LIFT = 0.5;
    private static final double STEAM_DRY = 1.5;
    private static final int STEAM_DEBRIS = 32;
    private static final String DEBRIS_TAG = "nuclearsq_debris";
    private static final float NEAR_SOUND_VOLUME = 5f;
    private static final double PARTICLE_RANGE = 512;

    public record Blast(int radius, float scale, float maxDamage, double damageRange, int flashTicks, boolean heavy) {
        public static final Codec<Blast> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.fieldOf("radius").forGetter(Blast::radius),
                Codec.FLOAT.fieldOf("scale").forGetter(Blast::scale),
                Codec.FLOAT.fieldOf("max_damage").forGetter(Blast::maxDamage),
                Codec.DOUBLE.fieldOf("damage_range").forGetter(Blast::damageRange),
                Codec.INT.fieldOf("flash_ticks").forGetter(Blast::flashTicks),
                Codec.BOOL.fieldOf("heavy").forGetter(Blast::heavy)
        ).apply(i, Blast::new));

        public double flashRange() { return 320 * scale; }
        public double cloudRange() { return 700 * scale; }
        public int burnWidth() { return Math.round(25 * scale); }

        public double yield() { return Math.pow(scale * BASE_RADIUS / C_CRATER, 3); }

        public int falloutRadius() {
            return (int) Math.min(NuclearConfig.FALLOUT_MAX_RADIUS.get(), Math.round(C_FALLOUT * Math.pow(this.yield(), 0.40)));
        }

        public static Blast reactor() {
            float s = ofYield(NuclearConfig.REACTOR_YIELD.get() * NuclearConfig.blastFactor(), false).scale();
            int r = Math.max(1, Math.round(STEAM_RADIUS * s));
            return new Blast(r, s, 60f * s, 2.5 * r, 0, false);
        }

        public static Blast bomb() {
            return ofYield(NuclearConfig.BOMB_YIELD.get() * NuclearConfig.blastFactor(), true);
        }

        public static Blast largeBomb() {
            return ofYield(NuclearConfig.LARGE_BOMB_YIELD.get() * NuclearConfig.blastFactor(), true);
        }

        public static Blast tsarBomb() {
            return ofYield(NuclearConfig.TSAR_BOMB_YIELD.get() * NuclearConfig.blastFactor(), true);
        }

        public static Blast ofYield(double yield, boolean heavy) {
            double cbrt = Math.cbrt(yield);
            double craterR = C_CRATER * cbrt;
            int r = (int) Math.min(MAX_RADIUS, Math.round(craterR));
            float s = (float) (craterR / BASE_RADIUS);
            int flash = heavy ? Math.round(160 * Math.min(s, 1.6f)) : 160;
            return new Blast(r, s, 200f * s, C_LIGHT * cbrt, flash, heavy);
        }
    }

    public static final double RIM_WIDTH = 1.3;
    public static final double RIM_DEPTH = 0.32;
    private static final int RIM_CELL = 9;

    static double rimNoise(int x, int z, int seed) {
        int cx = Math.floorDiv(x, RIM_CELL), cz = Math.floorDiv(z, RIM_CELL);
        double fx = (x - cx * RIM_CELL) / (double) RIM_CELL, fz = (z - cz * RIM_CELL) / (double) RIM_CELL;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        double a = hash(cx, cz, seed), b = hash(cx + 1, cz, seed), c = hash(cx, cz + 1, seed), d = hash(cx + 1, cz + 1, seed);
        return (a + (b - a) * fx) + ((c + (d - c) * fx) - (a + (b - a) * fx)) * fz;
    }

    private static double hash(int x, int z, int seed) {
        long h = x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL ^ seed * 0x165667B19E3779F9L;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return (h >>> 11) / (double) (1L << 53);
    }

    public static boolean inCrater(int r, int seed, int x, int z, long dx, long dy, long dz, int margin) {
        long rs = r - margin;
        if (dx * dx + dy * dy + dz * dz <= rs * rs) return true;
        double n = rimNoise(x, z, seed);
        double rr = r * RIM_WIDTH * (0.86 + 0.26 * n) - margin;
        double hh = r * RIM_DEPTH * (0.75 + 0.5 * rimNoise(x + 4711, z - 1337, seed)) - margin;
        if (rr <= 0 || hh <= 0) return false;
        double ex = (dx * dx + dz * dz) / (rr * rr), ey = (dy * dy) / (hh * hh);
        return ex + ey <= 1.0;
    }

    public static int craterSeed(BlockPos center) {
        return center.hashCode();
    }

    static final class CraterJob implements BlastJob {
        static final MapCodec<CraterJob> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                com.sqc.nuclearsq.compat.dfu.McCodecs.BLOCK_POS.fieldOf("center").forGetter(j -> j.center),
                Codec.INT.fieldOf("radius").forGetter(j -> j.radius),
                Codec.INT.fieldOf("section").forGetter(j -> j.section)
        ).apply(i, CraterJob::new));
        static final Type<CraterJob> TYPE = new Type<>("crater", CODEC);

        final BlockPos center;
        final int radius, seed;
        final long[] sections;
        int section;
        int local = 0;
        boolean direct = false;
        int waited = 0;
        final LongOpenHashSet dirty = new LongOpenHashSet();
        int ticksSinceFlush = 0;
        final Long2IntOpenHashMap lastSection = new Long2IntOpenHashMap();
        long[] relightQueue;
        int relightIndex;
        java.util.concurrent.CompletableFuture<?> lightWait;

        CraterJob(BlockPos center, int radius, int section) {
            this.center = center;
            this.radius = radius;
            this.seed = craterSeed(center);
            this.sections = sectionsOf(center, radius);
            this.section = Math.min(section, sections.length);
            this.lastSection.defaultReturnValue(-1);
            for (int i = 0; i < sections.length; i++)
                lastSection.put(ChunkPos.asLong(SectionPos.x(sections[i]), SectionPos.z(sections[i])), i);
        }

        @Override
        public Type<?> type() { return TYPE; }

        @Override
        public boolean tick(WorldServer world, BlastJobs.Budget budget) {
            boolean done = !budget.craterStopped && tickCrater(world, this, budget);
            if (!done && ticksSinceFlush >= FLUSH_TICKS) flush(world, this, FLUSH_CHUNKS, false);
            return done;
        }

        @Override
        public void onStopping(WorldServer world) {
            flush(world, this, Integer.MAX_VALUE, true);
        }
    }

    private static long[] sectionsOf(BlockPos c, int r) {
        List<long[]> found = new ArrayList<>();
        long r2 = (long) r * r;
        double rimR = r * RIM_WIDTH * 1.12 + 1, rimH = r * RIM_DEPTH * 1.25 + 1;
        int h = (int) Math.ceil(rimR);
        for (int sx = (c.getX() - h) >> 4; sx <= (c.getX() + h) >> 4; sx++)
            for (int sy = (c.getY() - r) >> 4; sy <= (c.getY() + r) >> 4; sy++)
                for (int sz = (c.getZ() - h) >> 4; sz <= (c.getZ() + h) >> 4; sz++) {
                    long dx = axisGap(c.getX(), sx), dy = axisGap(c.getY(), sy), dz = axisGap(c.getZ(), sz);
                    boolean sphere = dx * dx + dy * dy + dz * dz <= r2;
                    boolean rim = (dx * dx + dz * dz) / (rimR * rimR) + (dy * dy) / (rimH * rimH) <= 1.0;
                    if (!sphere && !rim) continue;
                    long mx = (sx << 4) + 8 - c.getX(), my = (sy << 4) + 8 - c.getY(), mz = (sz << 4) + 8 - c.getZ();
                    found.add(new long[]{SectionPos.asLong(sx, sy, sz), mx * mx + mz * mz, ChunkPos.asLong(sx, sz), my * my});
                }
        found.sort(Comparator.<long[]>comparingLong(a -> a[1]).thenComparingLong(a -> a[2]).thenComparingLong(a -> a[3]));
        return found.stream().mapToLong(a -> a[0]).toArray();
    }

    private static long axisGap(int v, int s) {
        int lo = s << 4, hi = lo + 15;
        return v < lo ? lo - v : (v > hi ? v - hi : 0);
    }

    private static final float BURN_DESTROY = 0.35f;
    private static final float BURN_IGNITE = 0.6f;
    private static final int BURN_COLUMNS_PER_TICK = 400;
    private static final int BURN_DOWN = 20, BURN_UP = 60;
    static final long BURN_BUDGET_NS = 6_000_000L;
    private static final float SCORCH_INNER = 0.95f, SCORCH_OUTER = 0.35f;
    private static final EnumFacing[] FIRE_DIRS = {EnumFacing.UP, EnumFacing.NORTH, EnumFacing.SOUTH, EnumFacing.EAST, EnumFacing.WEST};
    private static final int REMOVE_FLAGS = 2 | 0;
    private static final int INNER_FLAGS = REMOVE_FLAGS | 16;
    private static final int SLOW_BLOCK_COST = 3;
    private static final int FLUSH_TICKS = 1;
    private static final int FLUSH_CHUNKS = 64;
    private static final int RELIGHT_CHUNKS = 16;
    private static final int SMALL_CRATER_SECTIONS = 200;

    static final class BurnJob implements BlastJob {
        static final MapCodec<BurnJob> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                com.sqc.nuclearsq.compat.dfu.McCodecs.BLOCK_POS.fieldOf("center").forGetter(j -> j.center),
                Codec.INT.fieldOf("inner").forGetter(j -> j.inner),
                Codec.INT.fieldOf("width").forGetter(j -> j.outer - j.inner),
                Codec.INT.fieldOf("index").forGetter(j -> j.index)
        ).apply(i, BurnJob::new));
        static final Type<BurnJob> TYPE = new Type<>("burn", CODEC);

        final BlockPos center;
        final int inner, outer, side;
        int index;
        int waited = 0;

        BurnJob(BlockPos center, int inner, int width, int index) {
            this.center = center;
            this.inner = inner;
            this.outer = inner + width;
            this.side = 2 * outer + 1;
            this.index = index;
        }

        @Override
        public Type<?> type() { return TYPE; }

        @Override
        public boolean tick(WorldServer world, BlastJobs.Budget budget) {
            if (budget.burnStopped) return false;
            long deadline = budget.burnDeadline();
            tickBurn(world, this, deadline);
            if (System.nanoTime() > deadline) budget.burnStopped = true;
            return index >= side * side;
        }
    }

    static final class ShockJob implements BlastJob {
        static final MapCodec<ShockJob> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                com.sqc.nuclearsq.compat.dfu.McCodecs.VEC3.fieldOf("center").forGetter(j -> j.center),
                Blast.CODEC.fieldOf("blast").forGetter(j -> j.blast),
                com.sqc.nuclearsq.compat.dfu.McCodecs.UUID_CODEC.listOf().fieldOf("hit").forGetter(j -> List.copyOf(j.hit)),
                Codec.INT.fieldOf("age").forGetter(j -> j.age)
        ).apply(i, ShockJob::new));
        static final Type<ShockJob> TYPE = new Type<>("shock", CODEC);

        final Vec3d center;
        final Blast blast;
        final Set<UUID> hit = new LinkedHashSet<>();
        int age;

        ShockJob(Vec3d center, Blast blast, List<UUID> hit, int age) {
            this.center = center;
            this.blast = blast;
            this.hit.addAll(hit);
            this.age = age;
        }

        double front() { return age * SHOCK_SPEED; }

        @Override
        public Type<?> type() { return TYPE; }

        @Override
        public boolean tick(WorldServer world, BlastJobs.Budget budget) {
            age++;
            hitShock(world, this);
            return front() > blast.damageRange();
        }
    }

    private static final int MAX_WAIT = 200;

    private static final int PREFETCH_EVERY = 20;
    private static final int PREFETCH_SECTIONS = 1024, PREFETCH_ROWS = 16;

    private static void requestChunk(WorldServer lv, int cx, int cz) {
        // 1.12 has no chunk tickets: Forge loads saved chunks async, missing ones are generated right away
        lv.getChunkProvider().loadChunk(cx, cz, () -> {});
    }

    private static void prefetchCrater(WorldServer lv, CraterJob job) {
        LongOpenHashSet seen = new LongOpenHashSet();
        int end = Math.min(job.sections.length, job.section + 1 + PREFETCH_SECTIONS);
        for (int i = job.section + 1; i < end && seen.size() < NuclearConfig.CHUNK_LOADS.get(); i++) {
            long sp = job.sections[i];
            int sx = SectionPos.x(sp), sz = SectionPos.z(sp);
            if (com.sqc.nuclearsq.compat.Vecs.hasChunk(lv, sx, sz) || !seen.add(ChunkPos.asLong(sx, sz))) continue;
            requestChunk(lv, sx, sz);
        }
    }

    private static void prefetchBurn(WorldServer lv, BurnJob job) {
        LongOpenHashSet seen = new LongOpenHashSet();
        long out2 = (long) job.outer * job.outer;
        int total = job.side * job.side, end = (int) Math.min(total, job.index + 1 + (long) PREFETCH_ROWS * job.side);
        for (int i = job.index + 1; i < end && seen.size() < NuclearConfig.CHUNK_LOADS.get(); i++) {
            int dx = i / job.side - job.outer, dz = i % job.side - job.outer;
            if ((long) dx * dx + (long) dz * dz > out2) continue;
            int cx = (job.center.getX() + dx) >> 4, cz = (job.center.getZ() + dz) >> 4;
            if (com.sqc.nuclearsq.compat.Vecs.hasChunk(lv, cx, cz) || !seen.add(ChunkPos.asLong(cx, cz))) continue;
            requestChunk(lv, cx, cz);
        }
    }

    public static void detonate(WorldServer world, Vec3d c) {
        detonate(world, c, Blast.reactor(), true);
    }

    public static void detonate(WorldServer world, Vec3d c0, Blast blast) {
        if (NuclearConfig.BOMBS_ENABLED.get()) detonate(world, c0, blast, false);
    }

    private static void detonate(WorldServer world, Vec3d c0, Blast blast, boolean steam) {
        Vec3d c = com.sqc.nuclearsq.compat.sable.SableCompat.toWorld(world, c0);
        if (MinecraftForge.EVENT_BUS.post(new NuclearDetonationEvent(world, c, blast))) return;
        Vec3d core = c;
        if (steam) {
            c = c.add(0, blast.radius() * STEAM_LIFT, 0);
            sendFar(world, ParticleTypes.CLOUD, c, 120, blast.radius() * 0.4, blast.radius(), blast.radius() * 0.4);
            sendFar(world, ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, c, 60, blast.radius() * 0.3, blast.radius() * 0.5, blast.radius() * 0.3);
        } else {
            PacketDistributor.sendToPlayersNear(world, null, c.x, c.y, c.z, blast.flashRange(), new ExplosionFlashPayload(blast.flashTicks(), c.x, c.y, c.z, (float) blast.flashRange()));
            PacketDistributor.sendToPlayersNear(world, null, c.x, c.y, c.z, blast.cloudRange(),
                    new MushroomCloudPayload(c.x, c.y, c.z, blast.scale(), blast.heavy()));
        }

        world.newExplosion(null, c.x, c.y, c.z, blast.heavy() ? 10.0f : 6.0f, false, false);
        double spread = steam ? blast.radius() * 0.5 : 30 * blast.scale();
        sendFar(world, ParticleTypes.EXPLOSION_EMITTER, c, Math.min(40, Math.round(12 * blast.scale() * blast.scale())), spread, spread, spread);
        if (!steam) sendFar(world, ParticleTypes.FLASH, c, blast.heavy() ? 16 : 6, 2.0 * blast.scale(), 2.0 * blast.scale(), 2.0 * blast.scale());
        if (blast.heavy()) {
            com.sqc.nuclearsq.compat.Particles.send(world, ParticleTypes.SONIC_BOOM, c.x, c.y + 2, c.z, 24, 6, 3, 6, 0.0);
            world.playSound(null, c.x, c.y, c.z, SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.BLOCKS, NEAR_SOUND_VOLUME, 0.5f);
            world.playSound(null, c.x, c.y, c.z, SoundEvents.ENTITY_LIGHTNING_THUNDER, SoundCategory.BLOCKS, NEAR_SOUND_VOLUME, 0.5f);
        }

        if (NuclearConfig.DESTROY_BLOCKS.get()) com.sqc.nuclearsq.kit.KitMarks.nuke(world, com.sqc.nuclearsq.compat.Vecs.containing(c), blast.radius());
        if (NuclearConfig.DESTROY_BLOCKS.get()) vaporize(world, c, blast.radius());
        if (steam && NuclearConfig.DESTROY_BLOCKS.get()) {
            evaporate(world, com.sqc.nuclearsq.compat.Vecs.containing(core), (int) Math.round(blast.radius() * STEAM_DRY));
            debris(world, com.sqc.nuclearsq.compat.Vecs.containing(c), blast.radius());
        }

        ShockJob shock = new ShockJob(c, blast, List.of(), 0);
        hitShock(world, shock);
        BlastJobs.add(world, shock);

        RadiationManager.addCore(world, core, blast.scale());
        RadiationManager.scatterFallout(world, core, blast.radius(), blast.scale(), blast.falloutRadius());
        AshFall.start(world, c, blast.radius());

        BlockPos center = com.sqc.nuclearsq.compat.Vecs.containing(c);
        if (NuclearConfig.DESTROY_BLOCKS.get()) {
            LOGGER.info("Nuclear detonation at {}: crater radius {}, light damage range {}, fallout radius {}, yield {}",
                    center, blast.radius(), Math.round(blast.damageRange()), blast.falloutRadius(), Math.round(blast.yield() * 100) / 100.0);
            BlastJobs.add(world, new CraterJob(center, blast.radius(), 0));
            BlastJobs.add(world, new BurnJob(center, (int) Math.round(blast.radius() * RIM_WIDTH), steam ? blast.radius() / 2 : blast.burnWidth(), 0));
            BlastAftermath.shatter(world, c, (int) Math.round(blast.radius() * RIM_WIDTH), (int) Math.ceil(blast.damageRange()));
            BlastAftermath.flatten(world, c, (int) Math.round(blast.radius() * RIM_WIDTH * 0.85),
                    (int) Math.min(Math.ceil(blast.damageRange()), Math.round(blast.radius() * RIM_WIDTH * BlastAftermath.FLATTEN_REACH)));
        }
    }

    static void sendFar(WorldServer world, Particles.Opt type, Vec3d c, int count, double dx, double dy, double dz) {
        double r2 = PARTICLE_RANGE * PARTICLE_RANGE;
        for (EntityPlayerMP p : world.getPlayers(EntityPlayerMP.class, x -> true))
            if (com.sqc.nuclearsq.compat.M12.distanceToSqr(p, c) <= r2) com.sqc.nuclearsq.compat.Particles.send(world, p, type, true, c.x, c.y, c.z, count, dx, dy, dz, 0.0);
    }

    private static void evaporate(WorldServer world, BlockPos center, int r) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            int x = center.getX() + dx, z = center.getZ() + dz;
            if (!com.sqc.nuclearsq.compat.Vecs.hasChunk(world, x >> 4, z >> 4) || BlastShield.blocked(world, center, x >> 4, z >> 4)) continue;
            for (int dy = -r; dy <= r; dy++) {
                if (dx * dx + dy * dy + dz * dz > r * r) continue;
                p.setPos(x, center.getY() + dy, z);
                IBlockState st = world.getBlockState(p);
                if (st.getMaterial() != net.minecraft.block.material.Material.WATER) continue;
                if (st.getPropertyKeys().contains(com.sqc.nuclearsq.multiblock.Waterlog.WATERLOGGED))
                    com.sqc.nuclearsq.compat.block.ExtraStates.set(world, p, st.withProperty(com.sqc.nuclearsq.multiblock.Waterlog.WATERLOGGED, false), 2);
                else if (st.getBlock() instanceof net.minecraft.block.BlockLiquid || com.sqc.nuclearsq.compat.M12.canBeReplaced(st))
                    com.sqc.nuclearsq.compat.block.ExtraStates.set(world, p, Blocks.AIR.getDefaultState(), 2);
            }
        }
    }

    private static void debris(WorldServer world, BlockPos center, int r) {
        int seed = craterSeed(center);
        var rnd = world.rand;
        for (int i = 0, n = 0; i < STEAM_DEBRIS * 8 && n < STEAM_DEBRIS; i++) {
            int dx = rnd.nextInt(2 * r + 1) - r, dy = rnd.nextInt(2 * r + 1) - r, dz = rnd.nextInt(2 * r + 1) - r;
            BlockPos p = center.add(dx, dy, dz);
            IBlockState st = world.getBlockState(p);
            if (st.getMaterial().equals(net.minecraft.block.material.Material.AIR) || com.sqc.nuclearsq.compat.M12.hasBlockEntity(st) || st.getBlockHardness(world, p) < 0 || st.getMaterial().isLiquid()
                    || "nuclearsq".equals(com.sqc.nuclearsq.compat.reg.BuiltInRegistries.BLOCK.getKey(st.getBlock()).getNamespace())
                    || !inCrater(r, seed, p.getX(), p.getZ(), dx, dy, dz, 1) || BlastShield.blocked(world, center, p.getX() >> 4, p.getZ() >> 4))
                continue;
            EntityFallingBlock fb = new EntityFallingBlock(world, p.getX() + 0.5, p.getY(), p.getZ() + 0.5, st);
            fb.fallTime = 1;
            com.sqc.nuclearsq.compat.block.ExtraStates.set(world, p, Blocks.AIR.getDefaultState(), 3);
            double a = rnd.nextDouble() * Math.PI * 2, v = 0.5 + rnd.nextDouble() * 0.7;
            fb.motionX = Math.cos(a) * v; fb.motionY = 0.7 + rnd.nextDouble() * 0.7; fb.motionZ = Math.sin(a) * v;
            fb.shouldDropItem = false;
            fb.addTag(DEBRIS_TAG);
            fb.velocityChanged = true;
            world.spawnEntity(fb);
            n++;
        }
    }

    private static void vaporize(WorldServer world, Vec3d c, int r) {
        BlockPos center = com.sqc.nuclearsq.compat.Vecs.containing(c);
        int seed = craterSeed(center);
        double reach = r * RIM_WIDTH * 1.12 + 1;
        AxisAlignedBB box = new AxisAlignedBB(c.x - reach, c.y - r, c.z - reach, c.x + reach, c.y + r * RIM_DEPTH * 1.25 + 1, c.z + reach);
        for (Entity e : world.getEntitiesInAABBexcluding((Entity) null, box, NuclearExplosion::vaporizes)) {
            BlockPos p = e.getPosition();
            if (inCrater(r, seed, p.getX(), p.getZ(), p.getX() - center.getX(), p.getY() - center.getY(), p.getZ() - center.getZ(), 0)
                    && !BlastShield.blocked(world, center, p.getX() >> 4, p.getZ() >> 4))
                e.setDead();
        }
    }

    private static boolean vaporizes(Entity e) {
        if (e instanceof FallingBombEntity || e.getTags().contains(DEBRIS_TAG)) return false;
        return e instanceof EntityItem || e instanceof EntityXPOrb || e instanceof EntityHanging
                || e instanceof EntityMinecart || e instanceof EntityBoat || e instanceof EntityFallingBlock || e instanceof IProjectile;
    }

    private static void hitShock(WorldServer world, ShockJob job) {
        double range = job.blast.damageRange(), front = Math.min(range, job.front());
        Vec3d c = job.center;
        for (EntityLivingBase e : world.getEntitiesWithinAABB(EntityLivingBase.class, new AxisAlignedBB(c, c).grow(front))) {
            double d = e.getPositionVector().distanceTo(c);
            if (d > front || !job.hit.add(e.getUniqueID())) continue;
            double f = 1.0 - d / range;
            e.attackEntityFrom(net.minecraft.util.DamageSource.causeExplosionDamage((EntityLivingBase) null), (float) (job.blast.maxDamage() * f));
            if (job.blast.heavy() && d > 0.1) {
                Vec3d push = e.getPositionVector().subtract(c).normalize().scale(4.0 * f);
                e.addVelocity(push.x, 0.6 * f + push.y * 0.3, push.z);
                e.velocityChanged = true;
            }
        }
    }

    public static boolean changingBlocks() {
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        return server != null && BlastJobs.changingBlocks(server);
    }

    private static boolean tickCrater(WorldServer lv, CraterJob job, BlastJobs.Budget budget) {
        long deadline = budget.craterDeadline();
        int perTick = budget.craterPerTick();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        IBlockState air = Blocks.AIR.getDefaultState();
        job.ticksSinceFlush++;
        int cx = job.center.getX(), cy = job.center.getY(), cz = job.center.getZ();
        for (; job.section < job.sections.length; job.section++, job.local = 0, job.direct = false) {
            long sp = job.sections[job.section];
            int sx = SectionPos.x(sp), sy = SectionPos.y(sp), sz = SectionPos.z(sp);
            if (sy < 0 || sy >= 16) continue;
            if (!com.sqc.nuclearsq.compat.Vecs.hasChunk(lv, sx, sz)) {
                if (job.waited++ < MAX_WAIT) {
                    requestChunk(lv, sx, sz);
                    if (job.waited % PREFETCH_EVERY == 1) prefetchCrater(lv, job);
                    return false;
                }
                job.waited = 0;
                continue;
            }
            job.waited = 0;
            if (BlastShield.blocked(lv, job.center, sx, sz)) continue;
            Chunk chunk = lv.getChunk(sx, sz);
            ExtendedBlockStorage sec = chunk.getBlockStorageArray()[sy];
            if (job.local == 0 && (sec == Chunk.NULL_BLOCK_STORAGE || sec.isEmpty())) continue;
            if (sec == Chunk.NULL_BLOCK_STORAGE) continue;
            int bx = sx << 4, by = sy << 4, bz = sz << 4;
            if (job.local == 0 && !job.direct && sectionInsideSphere(job.radius, cx, cy, cz, bx, by, bz)
                    && !maybeHas(sec, st -> needsCarefulRemoval(lv, st))) {
                if (budget.craterBlocks >= perTick || System.nanoTime() > deadline) {
                    budget.craterStopped = true;
                    return false;
                }
                // whole section inside the sphere and nothing special in it: drop it (1.12: a missing section is air)
                chunk.getBlockStorageArray()[sy] = Chunk.NULL_BLOCK_STORAGE;
                budget.craterBlocks += SECTION_CLEAR_COST;
                markDirty(job, chunk);
                continue;
            }
            for (; job.local < 4096; job.local++) {
                if (budget.craterBlocks >= perTick || ((job.local & 255) == 255 && System.nanoTime() > deadline)) {
                    if (job.direct) markDirty(job, chunk);
                    budget.craterStopped = true;
                    return false;
                }
                int lx = job.local & 15, lz = (job.local >> 4) & 15, ly = job.local >> 8;
                long dx = bx + lx - cx, dy = by + ly - cy, dz = bz + lz - cz;
                IBlockState st = sec.get(lx, ly, lz);
                if (st.getMaterial().equals(net.minecraft.block.material.Material.AIR) || !inCrater(job.radius, job.seed, bx + lx, bz + lz, dx, dy, dz, 0)) continue;
                boolean inner = inCrater(job.radius, job.seed, bx + lx, bz + lz, dx, dy, dz, 1);
                budget.craterBlocks++;
                p.setPos(bx + lx, by + ly, bz + lz);
                if (st.getBlockHardness(lv, p) < 0) continue;
                if (inner && !com.sqc.nuclearsq.compat.M12.hasBlockEntity(st)) {
                    if (st.getBlock() instanceof com.sqc.nuclearsq.radiation.FalloutBlock) {
                        com.sqc.nuclearsq.radiation.RadiationManager.forgetFallout(lv, p);
                    }
                    sec.set(lx, ly, lz, air);
                    if (st.getLightValue() > 0) lv.checkLight(p);
                    job.direct = true;
                    continue;
                }
                budget.craterBlocks += SLOW_BLOCK_COST;
                if (com.sqc.nuclearsq.compat.M12.hasBlockEntity(st)) {
                    net.minecraft.tileentity.TileEntity te = lv.getTileEntity(p);
                    if (te instanceof net.minecraft.inventory.IInventory) ((net.minecraft.inventory.IInventory) te).clear();
                }
                com.sqc.nuclearsq.compat.block.ExtraStates.set(lv, p, air, inner ? INNER_FLAGS : REMOVE_FLAGS);
            }
            if (job.direct) markDirty(job, chunk);
        }
        if (!job.dirty.isEmpty()) {
            flush(lv, job, FLUSH_CHUNKS, false);
            return false;
        }
        if (!relight(lv, job)) return false;
        vaporize(lv, com.sqc.nuclearsq.compat.Vecs.atCenterOf(job.center), job.radius);
        BlastAftermath.glow(lv, job.center, job.radius);
        LOGGER.info("Nuclear crater at {} finished ({} sections)", job.center, job.sections.length);
        return true;
    }

    private static boolean maybeHas(ExtendedBlockStorage sec, java.util.function.Predicate<IBlockState> test) {
        IBlockState last = null;
        for (int i = 0; i < 4096; i++) {
            IBlockState st = sec.get(i & 15, i >> 8, (i >> 4) & 15);
            if (st == last) continue;
            last = st;
            if (test.test(st)) return true;
        }
        return false;
    }

    private static final int SECTION_CLEAR_COST = 128;

    private static boolean sectionInsideSphere(int r, int cx, int cy, int cz, int bx, int by, int bz) {
        long mx = Math.max(Math.abs(bx - cx), Math.abs(bx + 15 - cx));
        long my = Math.max(Math.abs(by - cy), Math.abs(by + 15 - cy));
        long mz = Math.max(Math.abs(bz - cz), Math.abs(bz + 15 - cz));
        long rs = r - 1;
        return mx * mx + my * my + mz * mz <= rs * rs;
    }

    private static boolean needsCarefulRemoval(WorldServer lv, IBlockState st) {
        return com.sqc.nuclearsq.compat.M12.hasBlockEntity(st) || st.getLightValue() > 0
                || st.getBlock() instanceof com.sqc.nuclearsq.radiation.FalloutBlock
                || st.getBlockHardness(lv, net.minecraft.util.math.BlockPos.ORIGIN) < 0;
    }

    private static void markDirty(CraterJob job, Chunk chunk) {
        if (job.dirty.add(com.sqc.nuclearsq.compat.M12.toLong(chunk.getPos()))) chunk.markDirty();
    }

    /** 1.12: rebuild height map + sky light of the chunk and resend it whole to the players watching it */
    private static void resend(WorldServer lv, Chunk chunk) {
        chunk.generateSkylightMap();
        PlayerChunkMapEntry entry = lv.getPlayerChunkMap().getEntry(chunk.x, chunk.z);
        if (entry != null && entry.isSentToPlayers()) entry.sendPacket(new SPacketChunkData(chunk, 65535));
    }

    private static void flush(WorldServer lv, CraterJob job, int max, boolean force) {
        if (job.dirty.isEmpty()) return;
        boolean small = job.sections.length <= SMALL_CRATER_SECTIONS;
        if (small) {
            max = Integer.MAX_VALUE;
            force = true;
        }
        job.ticksSinceFlush = 0;
        int sent = 0;
        LongIterator it = job.dirty.iterator();
        while (it.hasNext() && sent < max) {
            long key = it.nextLong();
            int px = (int) key, pz = (int) (key >>> 32);
            if (!com.sqc.nuclearsq.compat.Vecs.hasChunk(lv, px, pz)) {
                it.remove();
                continue;
            }
            if (!force && job.lastSection.get(key) >= job.section) continue;
            it.remove();
            sent++;
            resend(lv, lv.getChunk(px, pz));
        }
    }

    private static boolean relight(WorldServer lv, CraterJob job) {
        boolean small = job.sections.length <= SMALL_CRATER_SECTIONS;
        if (job.relightQueue == null) {
            LongOpenHashSet chunks = new LongOpenHashSet();
            for (long sp : job.sections)
                for (int ox = -1; ox <= 1; ox++)
                    for (int oz = -1; oz <= 1; oz++) chunks.add(ChunkPos.asLong(SectionPos.x(sp) + ox, SectionPos.z(sp) + oz));
            job.relightQueue = chunks.toLongArray();
            job.relightIndex = 0;
        }
        int end = small ? job.relightQueue.length : Math.min(job.relightQueue.length, job.relightIndex + RELIGHT_CHUNKS);
        for (; job.relightIndex < end; job.relightIndex++) {
            long key = job.relightQueue[job.relightIndex];
            int px = (int) key, pz = (int) (key >>> 32);
            if (!com.sqc.nuclearsq.compat.Vecs.hasChunk(lv, px, pz)) continue;
            Chunk chunk = lv.getChunk(px, pz);
            // neighbours of the crater: let 1.12's lighting spread sky light sideways into the pit
            chunk.resetRelightChecks();
            resend(lv, chunk);
        }
        return job.relightIndex >= job.relightQueue.length;
    }

    private static boolean scorch(WorldServer lv, BlockPos p, IBlockState st, java.util.Random rnd) {
        IBlockState above = lv.getBlockState(p.up());
        if (!above.getMaterial().equals(net.minecraft.block.material.Material.AIR) && !com.sqc.nuclearsq.compat.M12.canBeReplaced(above)) return false;
        IBlockState to;
        boolean podzol = st.getBlock() == Blocks.DIRT && st.getValue(net.minecraft.block.BlockDirt.VARIANT) == net.minecraft.block.BlockDirt.DirtType.PODZOL;
        if (st.getBlock() == Blocks.GRASS || st.getBlock() == Blocks.MYCELIUM || podzol || st.getBlock() == Blocks.GRASS_PATH) {
            to = rnd.nextFloat() < 0.6f ? Blocks.DIRT.getDefaultState().withProperty(net.minecraft.block.BlockDirt.VARIANT, net.minecraft.block.BlockDirt.DirtType.COARSE_DIRT) : Blocks.DIRT.getDefaultState();
        } else if (st.getBlock() == Blocks.SNOW_LAYER || st.getBlock() == Blocks.SNOW) {
            to = Blocks.AIR.getDefaultState();
        } else if (st.getBlock() == Blocks.ICE || st.getBlock() == Blocks.PACKED_ICE || st.getBlock() == Blocks.FROSTED_ICE) {
            to = lv.provider.doesWaterVaporize() ? Blocks.AIR.getDefaultState() : Blocks.WATER.getDefaultState();
        } else {
            return false;
        }
        com.sqc.nuclearsq.compat.block.ExtraStates.set(lv, p, to, to.getMaterial().equals(net.minecraft.block.material.Material.AIR) ? REMOVE_FLAGS : 3);
        return true;
    }

    private static void tickBurn(WorldServer lv, BurnJob job, long deadline) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        var rnd = lv.rand;
        long in2 = (long) job.inner * job.inner, out2 = (long) job.outer * job.outer;
        int total = job.side * job.side;
        int cy = job.center.getY();
        int yMin = Math.max(com.sqc.nuclearsq.compat.M12.getMinBuildHeight(lv), cy - BURN_DOWN);
        int yMax = Math.min(com.sqc.nuclearsq.compat.M12.getMaxBuildHeight(lv) - 1, cy + BURN_UP);
        long reach = Math.max(cy - yMin, yMax - cy);
        long skip2 = in2 - reach * reach;
        for (int n = 0; n < BURN_COLUMNS_PER_TICK && job.index < total; job.index++) {
            int dx = job.index / job.side - job.outer, dz = job.index % job.side - job.outer;
            long h2 = (long) dx * dx + (long) dz * dz;
            if (h2 > out2 || h2 <= skip2) continue;
            if (n > 0 && (n & 15) == 0 && System.nanoTime() > deadline) break;
            n++;
            int x = job.center.getX() + dx, z = job.center.getZ() + dz;
            if (!lv.isBlockLoaded(p.setPos(x, cy, z))) {
                if (job.waited++ < MAX_WAIT) {
                    requestChunk(lv, x >> 4, z >> 4);
                    if (job.waited % PREFETCH_EVERY == 1) prefetchBurn(lv, job);
                    break;
                }
                job.waited = 0;
                continue;
            }
            job.waited = 0;
            if (BlastShield.blocked(lv, job.center, x >> 4, z >> 4)) continue;
            float scorch = SCORCH_INNER - (SCORCH_INNER - SCORCH_OUTER)
                    * (float) MathHelper.clamp((Math.sqrt(h2) - job.inner) / Math.max(1, job.outer - job.inner), 0.0, 1.0);
            for (int y = yMin; y <= yMax; y++) {
                int dy = y - cy;
                long d2 = h2 + (long) dy * dy;
                if (d2 <= in2 || d2 > out2) continue;
                p.setPos(x, y, z);
                IBlockState st = lv.getBlockState(p);
                if (st.getMaterial().equals(net.minecraft.block.material.Material.AIR)) continue;
                if (rnd.nextFloat() < scorch && scorch(lv, p, st, rnd)) continue;
                if (st.getBlock().getFlammability(lv, p, EnumFacing.UP) <= 0) continue;
                if (rnd.nextFloat() < BURN_DESTROY) {
                    com.sqc.nuclearsq.compat.block.ExtraStates.set(lv, p, Blocks.AIR.getDefaultState(), REMOVE_FLAGS);
                } else if (rnd.nextFloat() < BURN_IGNITE) {
                    for (EnumFacing dir : FIRE_DIRS) {
                        q.setPos(p.getX() + dir.getXOffset(), p.getY() + dir.getYOffset(), p.getZ() + dir.getZOffset());
                        if (lv.getBlockState(q).getMaterial().equals(net.minecraft.block.material.Material.AIR)) {
                            IBlockState fire = Blocks.FIRE.getDefaultState();
                            if (Blocks.FIRE.canPlaceBlockAt(lv, q)) com.sqc.nuclearsq.compat.block.ExtraStates.set(lv, q, fire, 3);
                            break;
                        }
                    }
                }
            }
        }
    }
}
