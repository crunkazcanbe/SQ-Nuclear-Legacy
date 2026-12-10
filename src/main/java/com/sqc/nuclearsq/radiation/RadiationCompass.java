package com.sqc.nuclearsq.radiation;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class RadiationCompass {
    private RadiationCompass() {}

    public static final double RANGE = 64.0;
    public static final double MIN_SV_H = 5e-7;
    public static final double HERE_DISTANCE = 1.5;

    public static int level(double apparentSvH) {
        return GeigerCounterItem.level(apparentSvH);
    }

    public record Target(Vec3d pos, double apparentSvH, double distance) {
        public int level() {
            return RadiationCompass.level(apparentSvH);
        }

        public boolean here(Vec3d from) {
            double dx = pos.x - from.x, dz = pos.z - from.z;
            return Math.sqrt(dx * dx + dz * dz) < HERE_DISTANCE;
        }
    }

    public static final class Best {
        private final Vec3d from;
        private final double range2;
        private double bestSv;
        private double bx, by, bz, bd2;
        private boolean found;

        public Best(Vec3d from, double range) {
            this.from = from;
            this.range2 = range * range;
        }

        public void offer(double x, double y, double z, double svH) {
            double dx = x - from.x, dy = y - from.y, dz = z - from.z;
            double d2 = dx * dx + dy * dy + dz * dz;
            if (d2 > range2) return;
            double apparent = svH / Math.max(d2, 1.0);
            if (apparent < MIN_SV_H || (found && apparent <= bestSv)) return;
            found = true;
            bestSv = apparent;
            bx = x;
            by = y;
            bz = z;
            bd2 = d2;
        }

        public Target result() {
            return found ? new Target(new Vec3d(bx, by, bz), bestSv, Math.sqrt(bd2)) : null;
        }
    }

    public static Target scan(WorldServer lv, Vec3d from) {
        RadiationWorldData data = RadiationWorldData.get(lv);
        Best best = new Best(from, RANGE);
        long tick = lv.getMinecraftServer().getTickCounter();
        for (var en : data.emitters.long2ObjectEntrySet()) {
            if (en.getValue().until() < tick) continue;
            BlockPos p = BlockPos.fromLong(en.getLongKey());
            best.offer(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, en.getValue().svH());
        }
        long now = lv.getTotalWorldTime();
        for (RadiationWorldData.Core k : data.cores) {
            best.offer(k.pos().x, k.pos().y, k.pos().z, k.rateAt(now));
        }
        Contamination.Zones z = data.zones;
        z.forNear(from, RANGE, l -> {
            BlockPos p = BlockPos.fromLong(l);
            best.offer(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, z.get(p));
        });
        data.fallout.forNear(from, RANGE, l -> {
            BlockPos p = BlockPos.fromLong(l);
            best.offer(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, RadiationValues.FALLOUT_SV_H);
        });
        return best.result();
    }

    public static float bearingTurns(double playerYawDeg, double dx, double dz) {
        double targetYaw = Math.toDegrees(Math.atan2(-dx, dz));
        double turns = MathHelper.wrapDegrees(targetYaw - playerYawDeg) / 360.0;
        return (float) (turns - Math.floor(turns));
    }
}
