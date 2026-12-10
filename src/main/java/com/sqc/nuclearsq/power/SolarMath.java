package com.sqc.nuclearsq.power;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

public final class SolarMath {
    private SolarMath() {}

    public static final int SEA = 64, TOP = 192;
    public static final float RAIN_LOSS = 0.6f, THUNDER_LOSS = 0.5f, HEIGHT_BONUS = 0.25f;

    public static float daylight(World world) {
        float t = world.getCelestialAngle(1f);
        float c = MathHelper.cos(t * ((float) (Math.PI * 2)));
        return c <= 0 ? 0f : MathHelper.sqrt(c);
    }

    public static final float TRACK_MAX = ((float) Math.PI) / 4f;

    public static float trackedDaylight(World world) {
        float a = world.getCelestialAngle(1f) * ((float) (Math.PI * 2));
        if (a > ((float) Math.PI)) a -= ((float) (Math.PI * 2));
        float off = Math.abs(a);
        if (off >= ((float) (Math.PI / 2))) return 0f;
        if (off <= TRACK_MAX) return 1f;
        return MathHelper.sqrt(MathHelper.cos((off - TRACK_MAX) * ((float) (Math.PI / 2)) / (((float) (Math.PI / 2)) - TRACK_MAX)));
    }

    public static float track(World world, float partialTick) {
        if (!world.provider.hasSkyLight()) return 0f;
        float a = world.getCelestialAngle(partialTick) * ((float) (Math.PI * 2));
        if (a > ((float) Math.PI)) a -= ((float) (Math.PI * 2));
        if (Math.abs(a) <= ((float) (Math.PI / 2))) return MathHelper.clamp(a, -TRACK_MAX, TRACK_MAX);
        return Math.signum(a) * TRACK_MAX * (((float) Math.PI) - Math.abs(a)) / ((float) (Math.PI / 2));
    }

    public static float weather(World world) {
        return (1f - RAIN_LOSS * world.getRainStrength(1f)) * (1f - THUNDER_LOSS * world.getThunderStrength(1f));
    }

    public static float height(int y) {
        return 1f + HEIGHT_BONUS * MathHelper.clamp((y - SEA) / (float) (TOP - SEA), 0f, 1f);
    }

    public static float factor(World world, BlockPos sky) {
        return factor(world, sky, false);
    }

    public static float factor(World world, BlockPos sky, boolean tracked) {
        if (!world.provider.hasSkyLight() || world.provider.isNether() || !world.canSeeSky(sky)) return 0f;
        return (tracked ? trackedDaylight(world) : daylight(world)) * weather(world) * height(sky.getY());
    }
}
