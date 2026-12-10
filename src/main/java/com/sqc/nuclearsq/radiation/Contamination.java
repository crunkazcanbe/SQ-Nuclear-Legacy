package com.sqc.nuclearsq.radiation;

import java.util.ArrayList;
import java.util.List;
import java.util.function.LongConsumer;

import it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.Vec3d;

public final class Contamination {
    private Contamination() {}

    public static final float RESIDUE_SV_H = RadiationValues.RESIDUE_GROUND_SV_H;
    public static final double RESIDUE_CHANCE = 0.35;
    public static final float MAX_SV_H = RadiationValues.MAX_GROUND_SV_H;
    public static final float CLEAN_SV_H = RadiationValues.GROUND_CLEAN_SV_H;
    public static final double REACH = 16.0;
    public static final double PICKUP = RadiationValues.BODY_PICKUP;
    public static final double BODY_MAX = RadiationValues.BODY_MAX_SV_H;
    public static final double BODY_DECAY = RadiationValues.BODY_DECAY;
    public static final double SHOWER_KEEP = 0.2;

    public static final class Zones {
        private final RadiationWorldData owner;
        final Long2FloatOpenHashMap world = new Long2FloatOpenHashMap();
        final ChunkIndexedPositions index = new ChunkIndexedPositions();

        Zones(RadiationWorldData owner) {
            this.owner = owner;
        }

        void put(long p, float v) {
            if (v < CLEAN_SV_H) {
                if (world.containsKey(p)) {
                    world.remove(p);
                    index.remove(p);
                }
                return;
            }
            world.put(p, Math.min(MAX_SV_H, v));
            index.add(p);
        }

        public float get(BlockPos p) {
            return world.getOrDefault(p.toLong(), 0f);
        }

        public int size() {
            return world.size();
        }

        long[] positions() {
            return world.keySet().toLongArray();
        }

        public void setDirty() {
            owner.setDirty();
        }

        void forNear(Vec3d p, double reach, LongConsumer action) {
            index.forNear(p, reach, action);
        }
    }

    public static Zones zones(WorldServer lv) {
        return RadiationWorldData.get(lv).zones;
    }

    public static void add(WorldServer lv, BlockPos pos, float svH) {
        Zones z = zones(lv);
        z.put(pos.toLong(), z.get(pos) + svH);
        z.setDirty();
    }

    public static void depositNear(WorldServer lv, BlockPos center, int range, float svH) {
        var r = lv.rand;
        for (int tries = 0; tries < 6; tries++) {
            BlockPos p = center.add(r.nextInt(range * 2 + 1) - range, r.nextInt(range * 2 + 1) - range, r.nextInt(range * 2 + 1) - range);
            if (!lv.isBlockLoaded(p) || !lv.getBlockState(p).getMaterial().equals(net.minecraft.block.material.Material.AIR)) continue;
            BlockPos below = p.down();
            if (!lv.getBlockState(below).isSideSolid(lv, below, net.minecraft.util.EnumFacing.UP)) continue;
            if (isFixed(lv, p)) continue;
            add(lv, p, svH);
            return;
        }
    }

    public static int clean(WorldServer lv, BlockPos center, int r, float amount) {
        Zones z = zones(lv);
        List<Long> hit = new ArrayList<>();
        z.forNear(com.sqc.nuclearsq.compat.Vecs.atCenterOf(center), r + 1, l -> {
            if (Math.abs(com.sqc.nuclearsq.compat.M12.posX(l) - center.getX()) <= r && Math.abs(com.sqc.nuclearsq.compat.M12.posZ(l) - center.getZ()) <= r
                    && Math.abs(com.sqc.nuclearsq.compat.M12.posY(l) - center.getY()) <= r + 1) hit.add(l);
        });
        hit.removeIf(l -> isFixed(lv, BlockPos.fromLong(l)));
        for (long l : hit) z.put(l, z.world.get(l) - amount);
        if (!hit.isEmpty()) z.setDirty();
        return hit.size();
    }

    public static boolean isFixed(WorldServer lv, BlockPos pos) {
        return RadiationManager.isActiveSource(lv, pos) || RadiationManager.isActiveSource(lv, pos.down())
                || lv.getTileEntity(pos) instanceof com.sqc.nuclearsq.reactor.FuelRodBlockEntity
                || lv.getTileEntity(pos.down()) instanceof com.sqc.nuclearsq.reactor.FuelRodBlockEntity;
    }

    public static double rateAt(WorldServer lv, Vec3d p) {
        Zones z = zones(lv);
        if (z.world.isEmpty()) return 0;
        double[] sum = {0};
        z.forNear(p, REACH, l -> {
            double dx = com.sqc.nuclearsq.compat.M12.posX(l) + 0.5 - p.x, dy = com.sqc.nuclearsq.compat.M12.posY(l) + 0.5 - p.y, dz = com.sqc.nuclearsq.compat.M12.posZ(l) + 0.5 - p.z;
            double d2 = dx * dx + dy * dy + dz * dz;
            if (d2 <= REACH * REACH) sum[0] += z.world.get(l) / Math.max(d2, 1.0);
        });
        return sum[0];
    }

    static float underFoot(WorldServer lv, EntityLivingBase e) {
        Zones z = zones(lv);
        if (z.world.isEmpty()) return 0;
        BlockPos f = e.getPosition();
        float best = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = -1; dy <= 0; dy++) best = Math.max(best, z.world.getOrDefault(f.add(dx, dy, dz).toLong(), 0f));
            }
        }
        return best;
    }

    public static double body(EntityPlayer p) {
        Double b = com.sqc.nuclearsq.compat.attach.Attachments.getExisting(p, RadiationAttachments.BODY);
        return b == null ? 0 : b;
    }

    public static void setBody(EntityPlayer p, double svH) {
        if (svH < 1e-7) com.sqc.nuclearsq.compat.attach.Attachments.remove(p, RadiationAttachments.BODY);
        else com.sqc.nuclearsq.compat.attach.Attachments.set(p, RadiationAttachments.BODY, Math.min(BODY_MAX, svH));
    }

    static void tickBody(WorldServer lv, EntityPlayer p, double shielding) {
        double b = body(p) * BODY_DECAY;
        float ground = underFoot(lv, p);
        if (fallout(lv, p)) ground = Math.max(ground, (float) RadiationValues.FALLOUT_SV_H);
        if (ground > 0) b += ground * PICKUP * com.sqc.nuclearsq.NuclearConfig.radiationFactor() * (1.0 - shielding) * RadiationManager.iodineFactor(p) * RespiratorItem.dustFactor(p);
        double lose = b * RadiationValues.BODY_SPREAD;
        if (b >= RadiationValues.BODY_SPREAD_MIN_SV_H && lose >= CLEAN_SV_H) {
            BlockPos at = p.getPosition();
            if (zones(lv).get(at) < b && lv.getBlockState(at.down()).isSideSolid(lv, at.down(), net.minecraft.util.EnumFacing.UP)) {
                add(lv, at, (float) lose);
                b -= lose;
            }
        }
        setBody(p, b);
    }

    static boolean dirtyAir(WorldServer lv, EntityPlayer p) {
        return underFoot(lv, p) > 0 || fallout(lv, p);
    }

    private static boolean fallout(WorldServer lv, EntityPlayer p) {
        BlockPos f = p.getPosition();
        var block = com.sqc.nuclearsq.registry.CatalogRegistry.FALLOUT.get();
        return lv.getBlockState(f).getBlock() == block || lv.getBlockState(f.down()).getBlock() == block;
    }

    public static final double SPRAY_KEEP = 0.25;

    public static boolean sprayBody(EntityPlayer p) {
        double b = body(p);
        boolean items = ItemContamination.carried(p) > 0;
        if (b <= 0 && !items) return false;
        setBody(p, b * SPRAY_KEEP);
        ItemContamination.washInventory(p, SPRAY_KEEP);
        return true;
    }

    public static void wash(EntityPlayer p) {
        setBody(p, body(p) * SHOWER_KEEP);
        ItemContamination.washInventory(p, SHOWER_KEEP);
    }
}
