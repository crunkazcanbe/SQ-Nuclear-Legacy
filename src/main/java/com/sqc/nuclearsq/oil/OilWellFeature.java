package com.sqc.nuclearsq.oil;

import com.sqc.nuclearsq.NuclearConfig;

import javax.annotation.Nullable;

import net.minecraft.util.math.BlockPos;
import com.sqc.nuclearsq.compat.tags.BlockTags;
import java.util.Random;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraft.init.Blocks;
import net.minecraft.block.state.IBlockState;
import net.minecraftforge.fml.common.IWorldGenerator;

/** 1.12: an IWorldGenerator (overworld), same plan/placement as the original feature */
public class OilWellFeature implements IWorldGenerator {
    public static final int LEGACY_REGION = 4;

    public record Plan(int chunkX, int chunkZ, int x, int z, OilClass oilClass, int max, int fill) {}

    public OilWellFeature() {}

    public static int region() {
        return NuclearConfig.value(NuclearConfig.OIL_WELL_SPACING);
    }

    private static Random random(long seed, int rx, int rz) {
        return new java.util.Random(seed + rx * 341873128712L + rz * 132897987541L + 0x0C1L);
    }

    public static ChunkPos target(long seed, int region, int rx, int rz) {
        int idx = random(seed, rx, rz).nextInt(region * region);
        return new ChunkPos(rx * region + idx % region, rz * region + idx / region);
    }

    public static ChunkPos keptLegacy(long seed, int region, int rx, int rz) {
        ChunkPos t = target(seed, region, rx, rz);
        int minX = rx * region, minZ = rz * region, maxX = minX + region - 1, maxZ = minZ + region - 1;
        ChunkPos best = null;
        long bestD = Long.MAX_VALUE;
        for (int lx = Math.floorDiv(minX, LEGACY_REGION); lx <= Math.floorDiv(maxX, LEGACY_REGION); lx++) {
            for (int lz = Math.floorDiv(minZ, LEGACY_REGION); lz <= Math.floorDiv(maxZ, LEGACY_REGION); lz++) {
                ChunkPos c = target(seed, LEGACY_REGION, lx, lz);
                if (c.x < minX || c.x > maxX || c.z < minZ || c.z > maxZ) continue;
                long dx = c.x - t.x, dz = c.z - t.z, d = dx * dx + dz * dz;
                if (best == null || d < bestD || d == bestD && (c.x < best.x || c.x == best.x && c.z < best.z)) {
                    best = c;
                    bestD = d;
                }
            }
        }
        return best;
    }

    public static boolean keepsLegacy(long seed, int region, ChunkPos cp) {
        ChunkPos k = keptLegacy(seed, region, Math.floorDiv(cp.x, region), Math.floorDiv(cp.z, region));
        return k != null && k.x == cp.x && k.z == cp.z;
    }

    @Nullable
    public static Plan plan(long seed, int region, ChunkPos cp) {
        int rx = Math.floorDiv(cp.x, region), rz = Math.floorDiv(cp.z, region);
        Random r = random(seed, rx, rz);
        int idx = r.nextInt(region * region);
        if (cp.x != rx * region + idx % region || cp.z != rz * region + idx / region) return null;
        OilClass c = OilClass.roll(r);
        int max = (int) Math.round(c.base * (0.85 + 0.30 * r.nextDouble()));
        int fill = (int) Math.round(max * (0.75 + 0.25 * r.nextDouble()));
        int x = cp.getXStart() + 4 + r.nextInt(8), z = cp.getZStart() + 4 + r.nextInt(8);
        return new Plan(cp.x, cp.z, x, z, c, max, fill);
    }

    static boolean ground(IBlockState s) {
        return com.sqc.nuclearsq.compat.M12.is(s, BlockTags.DIRT) || com.sqc.nuclearsq.compat.M12.is(s, BlockTags.SAND) || com.sqc.nuclearsq.compat.M12.is(s, BlockTags.BASE_STONE_OVERWORLD) || com.sqc.nuclearsq.compat.M12.is(s, BlockTags.TERRACOTTA) || s.getBlock() == Blocks.GRAVEL;
    }

    private static int surface(World world, int x, int z) {
        if (!com.sqc.nuclearsq.compat.Vecs.hasChunk(world, x >> 4, z >> 4)) return -1; // no cascading worldgen
        int y = com.sqc.nuclearsq.compat.M12.surface(world, x, z) - 1;
        if (com.sqc.nuclearsq.compat.M12.surface(world, x, z) - 1 != y) return -1;
        return ground(world.getBlockState(new BlockPos(x, y, z))) ? y : -1;
    }

    public static void dropStainEntity(Chunk chunk, BlockPos pos) {
        IBlockState s = chunk.getBlockState(pos);
        if (com.sqc.nuclearsq.compat.M12.is(s, OilRegistry.WELL.get()) && !s.getValue(OilWellBlock.CORE)) chunk.removeTileEntity(pos);
    }

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkGenerator gen, IChunkProvider provider) {
        if (world.provider.getDimension() == 0) place(world, new ChunkPos(chunkX, chunkZ));
    }

    public boolean place(World world, ChunkPos origin) {
        Plan plan = plan(world.getSeed(), region(), origin);
        if (plan == null) return false;
        int x = plan.x(), z = plan.z();
        int y = surface(world, x, z);
        if (y < 0) return false;
        int rad = plan.oilClass().radius;
        IBlockState stain = OilRegistry.WELL.get().getDefaultState().withProperty(OilWellBlock.CORE, false);
        for (int dx = -rad; dx <= rad; dx++) {
            for (int dz = -rad; dz <= rad; dz++) {
                if (dx * dx + dz * dz > rad * rad + rad) continue;
                int sy = surface(world, x + dx, z + dz);
                if (sy < 0) continue;
                BlockPos p = new BlockPos(x + dx, sy, z + dz);
                com.sqc.nuclearsq.compat.block.ExtraStates.set(world, p, stain, 2);
                dropStainEntity(world.getChunk(p), p);
            }
        }
        BlockPos core = new BlockPos(x, y, z);
        com.sqc.nuclearsq.compat.block.ExtraStates.set(world, core, OilRegistry.WELL.get().getDefaultState(), 2);
        if (world.getTileEntity(core) instanceof OilWellBlockEntity be) be.init(plan.oilClass(), plan.max(), plan.fill(), world.getTotalWorldTime());
        return true;
    }
}
