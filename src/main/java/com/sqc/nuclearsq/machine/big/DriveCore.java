package com.sqc.nuclearsq.machine.big;

import com.sqc.nuclearsq.registry.ModSounds;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.math.BlockPos;
import com.sqc.nuclearsq.compat.Particles;
import com.sqc.nuclearsq.compat.Particles.ParticleTypes;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.WorldServer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class DriveCore {
    public static final int MAX_POWER = 200;
    public static final float MAX_HEAT = 1000f;
    public static final float HEAT_FULL = 0.7f;
    public static final float PASSIVE_COOLING = 0.20f;
    public static final float PRIMARY_COOLING_PER_MB = 0.001f;
    public static final float DRY_HEAT_PER_MB = 0.0025f;
    public static final float RED_ZONE = 0.8f;
    public static final float MELTDOWN_ABORT = 0.9f, RECOVER = 0.6f;
    public static final int MELTDOWN_TICKS = 250;
    public static final int HEAT_RISE_PCT = 80;
    public static final float PREHEAT_BONUS = 0.15f;
    public static final double LEAK_SV_H = com.sqc.nuclearsq.radiation.RadiationValues.REACTOR_LEAK_SV_H;

    private static final float HEAR_VOLUME = 3.2f;
    private static final double FAR_PARTICLE_RANGE = 256.0;

    private float heat, coolingAcc, lastCooling, insertion;
    private int meltdownTicks = MELTDOWN_TICKS;
    private float riseScale = HEAT_RISE_PCT / 100f;
    private double radiation;
    private boolean overheated;
    private int meltdown;
    private final CoreChemistry chem = new CoreChemistry();

    public CoreChemistry chem() { return chem; }

    void configure(int meltdownTicks, int risePct) {
        this.meltdownTicks = meltdownTicks > 0 ? meltdownTicks : MELTDOWN_TICKS;
        this.riseScale = (risePct > 0 ? risePct : HEAT_RISE_PCT) / 100f;
    }

    public void addCooling(float amount) {
        coolingAcc += amount;
    }

    boolean tick(WorldServer sl, Vec3d core, int tick, float insertion, int flowMb, int missingMb) {
        return tick(sl, core, tick, insertion, flowMb, missingMb, 1f, 0f);
    }

    boolean tick(WorldServer sl, Vec3d core, int tick, float insertion, int flowMb, int missingMb, float heatFactor, float coolerAdd) {
        this.insertion = MathHelper.clamp(insertion, 0f, 1f);
        float gen = this.insertion * HEAT_FULL * heatFactor + missingMb * DRY_HEAT_PER_MB;
        float passive = flowMb > 0 || coolingAcc > 0f ? PASSIVE_COOLING : 0f;
        lastCooling = passive + (flowMb * PRIMARY_COOLING_PER_MB + coolingAcc + coolerAdd) * chem.crudCoolingFactor();
        coolingAcc = 0f;
        float net = gen - lastCooling;
        if (net > 0f) net *= riseScale;
        heat = MathHelper.clamp(heat + net, 0f, MAX_HEAT);
        if (heat >= MAX_HEAT) overheated = true;
        else if (heat <= MAX_HEAT * RECOVER) overheated = false;
        effects(sl, core, tick);
        radiate(sl, core, tick);
        if (heat >= MAX_HEAT) {
            meltdown++;
            if (meltdown == 1) announce(sl, core, "message.nuclearsq.meltdown_server", meltdownTicks / 20);
            if (meltdown % 20 == 1) countdown(sl, core);
            if (meltdown >= meltdownTicks) {
                announce(sl, core, "message.nuclearsq.explosion_server", 0);
                meltdown = 0;
                heat = 0f;
                overheated = false;
                return true;
            }
        } else if (heat <= MAX_HEAT * MELTDOWN_ABORT) {
            meltdown = 0;
        }
        return false;
    }

    void idle() {
        chem.idle();
        coolingAcc = 0f;
        insertion = 0f;
        radiation = 0;
        lastCooling = 0f;
        if (heat <= MAX_HEAT * RECOVER) overheated = false;
        meltdown = 0;
    }

    private static void announce(WorldServer sl, Vec3d c, String key, int sec) {
        if (com.sqc.nuclearsq.NuclearConfig.ANNOUNCE_MELTDOWN.get()) sl.getMinecraftServer().getPlayerList().sendMessage(
                new com.sqc.nuclearsq.compat.gui.SqText.Translatable(key, (int) c.x, (int) c.y, (int) c.z, sec).withStyle(TextFormatting.RED));
    }

    private void countdown(WorldServer sl, Vec3d c) {
        int sec = (meltdownTicks - meltdown + 19) / 20;
        sl.playSound(null, com.sqc.nuclearsq.compat.Vecs.containing(c), SoundEvents.BLOCK_NOTE_PLING, SoundCategory.BLOCKS, HEAR_VOLUME,
                0.5f + 0.5f * meltdown / (float) meltdownTicks);
        for (EntityPlayerMP p : com.sqc.nuclearsq.compat.M12.serverPlayers(sl)) {
            if (com.sqc.nuclearsq.compat.M12.distanceToSqr(p, c) < 48 * 48) {
                p.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.reactor_meltdown", sec)
                        .withStyle(TextFormatting.RED, TextFormatting.BOLD), true);
            }
        }
    }

    private void radiate(WorldServer sl, Vec3d c, int tick) {
        boolean red = hot();
        radiation = com.sqc.nuclearsq.radiation.RadiationValues.REACTOR_POWER_SV_H * insertion + (red ? LEAK_SV_H : 0);
        if (tick % 20 != 0 || radiation <= 0) return;
        if (red) com.sqc.nuclearsq.radiation.RadiationManager.leak(sl, com.sqc.nuclearsq.compat.Vecs.containing(c), radiation);
        else com.sqc.nuclearsq.radiation.RadiationManager.emit(sl, com.sqc.nuclearsq.compat.Vecs.containing(c), radiation);
    }

    private void effects(WorldServer sl, Vec3d c, int tick) {
        if (heat < MAX_HEAT * RED_ZONE) return;
        if (tick % 40 == 0) sl.playSound(null, com.sqc.nuclearsq.compat.Vecs.containing(c), ModSounds.REACTOR_ALARM.get(), SoundCategory.BLOCKS, HEAR_VOLUME, 1f);
        if (tick % 2 == 0) {
            double a = sl.rand.nextDouble() * Math.PI * 2;
            far(sl, ParticleTypes.CLOUD, c.x + Math.cos(a) * 3.2, c.y + sl.rand.nextDouble() * 2, c.z + Math.sin(a) * 3.2,
                    Math.cos(a) * 0.18, 0.03, Math.sin(a) * 0.18);
            if (overheated) far(sl, ParticleTypes.LARGE_SMOKE, c.x, c.y + 4, c.z, 0, 0.2, 0);
        }
        if (tick % 25 == 0) sl.playSound(null, com.sqc.nuclearsq.compat.Vecs.containing(c), SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.BLOCKS, HEAR_VOLUME, 0.6f);
    }

    static void far(WorldServer sl, Particles.Opt p, double x, double y, double z, double dx, double dy, double dz) {
        for (EntityPlayerMP pl : com.sqc.nuclearsq.compat.M12.serverPlayers(sl)) {
            if (com.sqc.nuclearsq.compat.M12.distanceToSqr(pl, x, y, z) <= FAR_PARTICLE_RANGE * FAR_PARTICLE_RANGE) com.sqc.nuclearsq.compat.Particles.send(sl, pl, p, true, x, y, z, 0, dx, dy, dz, 1.0);
        }
    }

    public int power() {
        return overheated ? 0 : Math.round(MAX_POWER * insertion);
    }

    public float heat() { return heat; }

    public double radiationSvH() { return radiation; }

    public int heatPercent() { return Math.round(heat * 100f / MAX_HEAT); }

    public boolean overheated() { return overheated; }

    public boolean hot() { return heat >= MAX_HEAT * RED_ZONE; }

    public int meltdownLeft() { return meltdown > 0 ? meltdownTicks - meltdown : 0; }

    public float cooling() { return lastCooling; }

    public void setHeat(float value) {
        heat = MathHelper.clamp(value, 0f, MAX_HEAT);
        if (heat >= MAX_HEAT) overheated = true;
    }

    void save(NBTTagCompound tag) {
        tag.setFloat("heat", heat);
        tag.setBoolean("overheated", overheated);
        tag.setInteger("meltdown", meltdown);
        chem.save(tag);
    }

    void load(NBTTagCompound tag) {
        heat = MathHelper.clamp(tag.getFloat("heat"), 0f, MAX_HEAT);
        overheated = tag.getBoolean("overheated");
        meltdown = tag.getInteger("meltdown");
        chem.load(tag);
    }
}
