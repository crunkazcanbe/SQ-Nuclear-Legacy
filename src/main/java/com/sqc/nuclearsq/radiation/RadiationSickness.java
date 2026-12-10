package com.sqc.nuclearsq.radiation;

import static com.sqc.nuclearsq.radiation.RadiationValues.SV_DAMAGE;
import static com.sqc.nuclearsq.radiation.RadiationValues.SV_FATAL;
import static com.sqc.nuclearsq.radiation.RadiationValues.SV_FIRST_SIGNS;
import static com.sqc.nuclearsq.radiation.RadiationValues.SV_LETHAL;
import static com.sqc.nuclearsq.radiation.RadiationValues.SV_NAUSEA;
import static com.sqc.nuclearsq.radiation.RadiationValues.SV_SEVERE;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

import org.joml.Vector3f;

import net.minecraft.util.text.TextFormatting;
import com.sqc.nuclearsq.compat.Particles;
import com.sqc.nuclearsq.compat.Particles;
import com.sqc.nuclearsq.compat.Particles.ParticleTypes;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.WorldServer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import java.util.Random;
import net.minecraft.potion.PotionEffect;
import net.minecraft.init.MobEffects;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.FoodStats;
import net.minecraft.item.ItemStack;
import net.minecraft.init.Items;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.common.util.FakePlayer;

public final class RadiationSickness {
    private RadiationSickness() {}

    public static final int STAGE_NONE = 0;
    public static final int STAGE_FIRST_SIGNS = 1;
    public static final int STAGE_NAUSEA = 2;
    public static final int STAGE_SEVERE = 3;
    public static final int STAGE_DAMAGE = 4;
    public static final int STAGE_LETHAL = 5;
    public static final int STAGE_FATAL = 6;

    public static final int VOMIT_STOP_TICKS = 40;
    public static final int VOMIT_NAUSEA_TICKS = 100;
    public static final int VOMIT_SLOW_AMP = 6;
    private static final int LINGER_TICKS = 60;
    private static final int FIRST_VOMIT_MIN = 100, FIRST_VOMIT_MAX = 200;
    private static final double DOWN_HYSTERESIS = 1.1;

    private static final Particles.Opt VOMIT_DUST = com.sqc.nuclearsq.compat.Particles.dust(new Vector3f(0.45f, 0.5f, 0.12f), 1.2f);
    private static final Particles.Opt VOMIT_DUST_DARK = com.sqc.nuclearsq.compat.Particles.dust(new Vector3f(0.4f, 0.3f, 0.1f), 1.0f);

    private static final class State {
        int stage;
        long nextVomit = -1;
        long lastSeen;
    }

    private static final Map<UUID, State> STATES = new HashMap<>();
    private static long lastPrune = 0;

    public static int stage(double doseSv) {
        if (doseSv >= SV_FATAL) return STAGE_FATAL;
        if (doseSv >= SV_LETHAL) return STAGE_LETHAL;
        if (doseSv >= SV_DAMAGE) return STAGE_DAMAGE;
        if (doseSv >= SV_SEVERE) return STAGE_SEVERE;
        if (doseSv >= SV_NAUSEA) return STAGE_NAUSEA;
        if (doseSv >= SV_FIRST_SIGNS) return STAGE_FIRST_SIGNS;
        return STAGE_NONE;
    }

    public static int vomitIntervalTicks(int stage, Random r) {
        if (stage < STAGE_NAUSEA) return 0;
        if (stage == STAGE_NAUSEA) return 20 * (60 + r.nextInt(61));
        if (stage == STAGE_SEVERE) return 20 * (30 + r.nextInt(31));
        return 20 * (15 + r.nextInt(16));
    }

    public static double damagePerSecond(double dose) {
        int s = stage(dose);
        if (s < STAGE_DAMAGE) return 0;
        if (s == STAGE_DAMAGE) return 0.25 + 0.25 * (dose - SV_DAMAGE) / (SV_LETHAL - SV_DAMAGE);
        if (s == STAGE_LETHAL) return 1.0 + (dose - SV_LETHAL) / (SV_FATAL - SV_LETHAL);
        return 2.0 + 0.5 * (dose - SV_FATAL);
    }

    public static void tick(WorldServer lv, EntityLivingBase e, double doseSv, long now) {
        if (now - lastPrune >= 1200) prune(now);
        if (!e.isEntityAlive()) {
            STATES.remove(e.getUniqueID());
            return;
        }
        if (e instanceof EntityPlayer p && (p.isCreative() || p.isSpectator())) {
            STATES.remove(e.getUniqueID());
            return;
        }
        int s = stage(doseSv);
        State st = STATES.get(e.getUniqueID());
        if (s == STAGE_NONE && (st == null || stage(doseSv * DOWN_HYSTERESIS) == STAGE_NONE)) {
            STATES.remove(e.getUniqueID());
            return;
        }
        if (st == null) {
            st = new State();
            STATES.put(e.getUniqueID(), st);
        }
        st.lastSeen = now;
        Random r = e.getRNG();
        boolean player = e instanceof EntityPlayer;

        if (s > st.stage) {
            if (e instanceof EntityPlayerMP sp) announce(sp, s);
            if (player && s >= STAGE_NAUSEA) {
                long first = now + (st.stage < STAGE_NAUSEA
                        ? FIRST_VOMIT_MIN + r.nextInt(FIRST_VOMIT_MAX - FIRST_VOMIT_MIN + 1)
                        : vomitIntervalTicks(s, r) / 2);
                st.nextVomit = st.nextVomit < 0 ? first : Math.min(st.nextVomit, first);
            }
            st.stage = s;
        } else if (s < st.stage) {
            int down = stage(doseSv * DOWN_HYSTERESIS);
            if (down < st.stage) st.stage = down;
        }
        int eff = s;

        if (player) {
            if (eff >= STAGE_NAUSEA) {
                if (st.nextVomit < 0) st.nextVomit = now + vomitIntervalTicks(eff, r);
                if (now >= st.nextVomit) {
                    vomit(lv, e);
                    st.nextVomit = now + vomitIntervalTicks(eff, r);
                }
            } else {
                st.nextVomit = -1;
            }
            if (eff >= STAGE_SEVERE) {
                refresh(e, com.sqc.nuclearsq.compat.M12.effect(MobEffects.WEAKNESS, LINGER_TICKS, eff >= STAGE_LETHAL ? 1 : 0, true, false, true));
                refresh(e, com.sqc.nuclearsq.compat.M12.effect(net.minecraft.init.MobEffects.MINING_FATIGUE, LINGER_TICKS, eff >= STAGE_LETHAL ? 1 : 0, true, false, true));
            }
            if (eff >= STAGE_DAMAGE) {
                refresh(e, com.sqc.nuclearsq.compat.M12.effect(MobEffects.HUNGER, LINGER_TICKS, eff >= STAGE_FATAL ? 1 : 0, true, false, true));
            }
        }

        double dmg = damagePerSecond(doseSv);
        if (dmg > 0) {
            float amount;
            if (eff == STAGE_FATAL) {
                amount = (float) dmg;
            } else {
                int whole = (int) Math.floor(dmg);
                amount = whole + (r.nextDouble() < dmg - whole ? 1 : 0);
            }
            if (amount > 0) e.attackEntityFrom(com.sqc.nuclearsq.registry.ModDamageTypes.radiation(lv), amount);
        }
    }

    private static void refresh(EntityLivingBase e, PotionEffect inst) {
        PotionEffect cur = e.getActivePotionEffect(inst.getPotion());
        if (cur != null && cur.getAmplifier() >= inst.getAmplifier() && cur.getDuration() > 30) return;
        e.addPotionEffect(inst);
    }

    public static boolean vomit(WorldServer lv, EntityLivingBase e) {
        if (!e.isEntityAlive()) return false;
        if (e instanceof EntityPlayer p && (p.isCreative() || p.isSpectator())) return false;

        e.addPotionEffect(com.sqc.nuclearsq.compat.M12.effect(net.minecraft.init.MobEffects.SLOWNESS, VOMIT_STOP_TICKS, VOMIT_SLOW_AMP, false, false, true));
        e.addPotionEffect(com.sqc.nuclearsq.compat.M12.effect(net.minecraft.init.MobEffects.NAUSEA, VOMIT_NAUSEA_TICKS, 0, false, false, true));
        e.setSprinting(false);
        Vec3d v = new net.minecraft.util.math.Vec3d(e.motionX, e.motionY, e.motionZ);
        e.motionX = 0; e.motionY = Math.min(v.y, 0); e.motionZ = 0;
        e.velocityChanged = true;

        if (e instanceof EntityPlayer p) {
            FoodStats food = p.getFoodStats();
            food.setFoodLevel(Math.max(0, food.getFoodLevel() - 2));
            food.addExhaustion(4.0f);
        }

        Vec3d look = e.getLookVec();
        Vec3d flat = new Vec3d(look.x, 0, look.z);
        flat = flat.lengthSquared() < 1e-4 ? new Vec3d(0, 0, 1) : flat.normalize();
        Vec3d mouth = e.getPositionEyes(1.0F).add(flat.scale(0.35)).add(0, -0.2, 0);
        Random r = e.getRNG();
        Particles.Opt flesh = com.sqc.nuclearsq.compat.Particles.item(ParticleTypes.ITEM, new ItemStack(Items.ROTTEN_FLESH));
        Particles.Opt slime = com.sqc.nuclearsq.compat.Particles.item(ParticleTypes.ITEM, new ItemStack(Items.SLIME_BALL));
        for (int i = 0; i < 14; i++) {
            double sp = 0.12 + r.nextDouble() * 0.12;
            double dx = flat.x * sp + (r.nextDouble() - 0.5) * 0.06;
            double dz = flat.z * sp + (r.nextDouble() - 0.5) * 0.06;
            double dy = -0.02 - r.nextDouble() * 0.08;
            com.sqc.nuclearsq.compat.Particles.send(lv, i % 3 == 0 ? flesh : slime, mouth.x, mouth.y, mouth.z, 0, dx, dy, dz, 1.0);
        }
        Vec3d mid = mouth.add(flat.scale(0.3)).add(0, -0.3, 0);
        com.sqc.nuclearsq.compat.Particles.send(lv, VOMIT_DUST, mid.x, mid.y, mid.z, 18, 0.12, 0.3, 0.12, 0.02);
        com.sqc.nuclearsq.compat.Particles.send(lv, VOMIT_DUST_DARK, mid.x, mid.y - 0.3, mid.z, 10, 0.15, 0.25, 0.15, 0.02);
        Vec3d ground = e.getPositionVector().add(flat.scale(0.7));
        com.sqc.nuclearsq.compat.Particles.send(lv, VOMIT_DUST, ground.x, ground.y + 0.05, ground.z, 12, 0.25, 0.0, 0.25, 0.0);

        lv.playSound(null, mouth.x, mouth.y, mouth.z, net.minecraft.init.SoundEvents.ENTITY_PLAYER_BURP, SoundCategory.PLAYERS, 1.0f, 0.5f + r.nextFloat() * 0.1f);
        lv.playSound(null, mouth.x, mouth.y, mouth.z, net.minecraft.init.SoundEvents.ENTITY_SMALL_SLIME_SQUISH, SoundCategory.PLAYERS, 0.9f, 0.7f + r.nextFloat() * 0.2f);
        lv.playSound(null, ground.x, ground.y, ground.z, net.minecraft.init.SoundEvents.BLOCK_SLIME_STEP, SoundCategory.PLAYERS, 0.7f, 0.6f);
        return true;
    }

    private static void announce(EntityPlayerMP sp, int stage) {
        if (sp instanceof FakePlayer || sp.connection == null) return;
        String key = "message.nuclearsq.sickness." + stage;
        TextFormatting color = stage >= STAGE_DAMAGE ? TextFormatting.DARK_RED : stage >= STAGE_NAUSEA ? TextFormatting.RED : TextFormatting.YELLOW;
        if (stage == STAGE_FIRST_SIGNS) {
            sp.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable(key + ".sub").withStyle(color), true);
            return;
        }
        com.sqc.nuclearsq.compat.M12.title(sp, 10, stage >= STAGE_LETHAL ? 70 : 50, 20);
        com.sqc.nuclearsq.compat.M12.title(sp, new com.sqc.nuclearsq.compat.gui.SqText.Translatable(key + ".title").withStyle(color, TextFormatting.BOLD));
        com.sqc.nuclearsq.compat.M12.subtitle(sp, new com.sqc.nuclearsq.compat.gui.SqText.Translatable(key + ".sub").withStyle(TextFormatting.YELLOW));
    }

    private static void prune(long now) {
        lastPrune = now;
        for (Iterator<State> it = STATES.values().iterator(); it.hasNext();) {
            if (now - it.next().lastSeen > 1200) it.remove();
        }
    }

    static void clear() {
        STATES.clear();
        lastPrune = 0;
    }
}
