package com.sqc.nuclearsq.oil;
import com.sqc.nuclearsq.compat.reg.BuiltInRegistries;

import com.sqc.nuclearsq.NuclearConfig;
import com.sqc.nuclearsq.NuclearSQ;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

import javax.annotation.Nullable;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import com.sqc.nuclearsq.compat.tags.BlockTags;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.block.state.IBlockState;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod.EventBusSubscriber(modid = NuclearSQ.MODID)
public final class OilWellCleanup {
    private OilWellCleanup() {}

    public static final int SCAN_DEPTH = 24;
    private static final int PER_TICK = 16;
    private static final Queue<Long> PENDING = new ConcurrentLinkedQueue<>();

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        // ponytail: 1.12 worlds never had the old 4-chunk well spacing, so there is nothing to clean on chunk load
        // (no isNewChunk() here; scanning would delete current wells overlapping old plans). /nuclearsq oil clear still works.
        if (true) return;
        if (!(event.getWorld() instanceof WorldServer world) || world.provider.getDimension() != 0) return;
        if (!NuclearConfig.value(NuclearConfig.OIL_REMOVE_OLD_WELLS) || OilWellFeature.region() == OilWellFeature.LEGACY_REGION) return;
        ChunkPos cp = event.getChunk().getPos();
        if (OilWellFeature.plan(world.getSeed(), OilWellFeature.LEGACY_REGION, cp) != null) PENDING.add(com.sqc.nuclearsq.compat.M12.toLong(cp));
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.world instanceof WorldServer world) || world.provider.getDimension() != 0) return;
        for (int i = 0; i < PER_TICK; i++) {
            Long key = PENDING.poll();
            if (key == null) return;
            ChunkPos cp = new ChunkPos((int) (long) key, (int) (key >>> 32));
            if (com.sqc.nuclearsq.compat.Vecs.hasChunk(world, cp.x, cp.z)) clean(world, cp);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(WorldEvent.Unload event) {
        if (!event.getWorld().isRemote && event.getWorld().provider.getDimension() == 0) PENDING.clear();
    }

    public static int clean(WorldServer world, ChunkPos cp) {
        int region = OilWellFeature.region();
        if (region == OilWellFeature.LEGACY_REGION) return 0;
        OilWellFeature.Plan old = OilWellFeature.plan(world.getSeed(), OilWellFeature.LEGACY_REGION, cp);
        if (old == null || OilWellFeature.keepsLegacy(world.getSeed(), region, cp)) return 0;
        int rad = old.oilClass().radius;
        List<BlockPos> found = new ArrayList<>();
        for (int dx = -rad; dx <= rad; dx++) {
            for (int dz = -rad; dz <= rad; dz++) {
                if (dx * dx + dz * dz > rad * rad + rad) continue;
                BlockPos p = find(world, old.x() + dx, old.z() + dz);
                if (p != null) found.add(p);
            }
        }
        if (found.isEmpty()) return 0;
        for (BlockPos p : found) {
            Block above = world.getBlockState(p.up()).getBlock();
            if (above != OilRegistry.WELL.get() && BuiltInRegistries.BLOCK.getKey(above).getNamespace().equals(NuclearSQ.MODID)) return 0;
        }
        IBlockState around = surrounding(world, old.x(), old.z(), rad);
        for (BlockPos p : found) com.sqc.nuclearsq.compat.block.ExtraStates.set(world, p, around != null ? around : below(world.getBlockState(p.down())), 3);
        return found.size();
    }

    @Nullable
    private static BlockPos find(WorldServer world, int x, int z) {
        int top = com.sqc.nuclearsq.compat.M12.surface(world, x, z);
        int bottom = Math.max(com.sqc.nuclearsq.compat.M12.getMinBuildHeight(world), top - SCAN_DEPTH);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, top, z);
        for (int y = top; y >= bottom; y--) {
            p.setPos(x, y, z);
            if (com.sqc.nuclearsq.compat.M12.is(world.getBlockState(p), OilRegistry.WELL.get())) return p.toImmutable();
        }
        return null;
    }

    @Nullable
    private static IBlockState surrounding(WorldServer world, int x, int z, int rad) {
        Map<IBlockState, Integer> count = new HashMap<>();
        int inner = rad * rad + rad, outer = (rad + 3) * (rad + 3);
        for (int dx = -rad - 3; dx <= rad + 3; dx++) {
            for (int dz = -rad - 3; dz <= rad + 3; dz++) {
                int d = dx * dx + dz * dz;
                if (d <= inner || d > outer || !com.sqc.nuclearsq.compat.Vecs.hasChunk(world, (x + dx) >> 4, (z + dz) >> 4)) continue;
                int y = com.sqc.nuclearsq.compat.M12.surface(world, x + dx, z + dz) - 1;
                IBlockState s = world.getBlockState(new BlockPos(x + dx, y, z + dz));
                if (OilWellFeature.ground(s) && !com.sqc.nuclearsq.compat.M12.is(s, OilRegistry.WELL.get()) && !com.sqc.nuclearsq.compat.M12.hasBlockEntity(s)) count.merge(s.getBlock().getDefaultState(), 1, Integer::sum);
            }
        }
        IBlockState best = null;
        int n = 0;
        for (var e : count.entrySet()) {
            if (e.getValue() > n) {
                best = e.getKey();
                n = e.getValue();
            }
        }
        return best;
    }

    private static IBlockState below(IBlockState s) {
        if (com.sqc.nuclearsq.compat.M12.is(s, BlockTags.DIRT)) return Blocks.GRASS.getDefaultState();
        if (s.getBlock() == Blocks.SANDSTONE) return Blocks.SAND.getDefaultState();
        if (s.getBlock() == Blocks.RED_SANDSTONE) return Blocks.SAND.getDefaultState().withProperty(net.minecraft.block.BlockSand.VARIANT, net.minecraft.block.BlockSand.EnumType.RED_SAND);
        if (OilWellFeature.ground(s) && !com.sqc.nuclearsq.compat.M12.is(s, OilRegistry.WELL.get())) return s.getBlock().getDefaultState();
        return Blocks.DIRT.getDefaultState();
    }
}
