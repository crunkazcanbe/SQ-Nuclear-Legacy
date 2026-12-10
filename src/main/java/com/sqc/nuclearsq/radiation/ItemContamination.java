package com.sqc.nuclearsq.radiation;

import com.sqc.nuclearsq.registry.ModDataComponents;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraft.util.EnumHand;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

public final class ItemContamination {
    private ItemContamination() {}

    public static final float CLEAN = 1e-6f;
    public static final float MAX = 0.01f;
    public static final double HAND_FROM_GROUND = 0.02;
    public static final double HAND_FROM_BODY = 0.01;
    public static final double PICKUP_FROM_GROUND = 0.2;
    public static final double DROP_PER_SV = 0.0005;
    public static final double EAT_FACTOR = 10.0;

    public static float get(ItemStack s) {
        if (s.isEmpty()) return 0f;
        return com.sqc.nuclearsq.compat.item.Components.getOrDefault(s, ModDataComponents.CONTAMINATION.get(), 0f);
    }

    public static void set(ItemStack s, float svH) {
        if (s.isEmpty()) return;
        if (!(svH >= CLEAN)) com.sqc.nuclearsq.compat.item.Components.remove(s, ModDataComponents.CONTAMINATION.get());
        else com.sqc.nuclearsq.compat.item.Components.set(s, ModDataComponents.CONTAMINATION.get(), quantize(Math.min(MAX, svH)));
    }

    public static float quantize(float svH) {
        double step = Math.round(Math.log10(svH) * 8.0) / 8.0;
        return (float) Math.min(MAX, Math.pow(10.0, step));
    }

    public static void add(ItemStack s, float svH) {
        if (svH <= 0) return;
        set(s, get(s) + svH);
    }

    public static void atLeast(ItemStack s, float svH) {
        if (svH > get(s)) set(s, svH);
    }

    public static double carried(EntityPlayer p) {
        double sv = 0;
        var inv = p.inventory;
        for (int i = 0; i < inv.getSizeInventory(); i++) sv += get(inv.getStackInSlot(i));
        return sv;
    }

    public static void washInventory(EntityPlayer p, double keep) {
        var inv = p.inventory;
        for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack s = inv.getStackInSlot(i);
            float c = get(s);
            if (c > 0) set(s, (float) (c * keep));
        }
    }

    public static void tickPlayer(WorldServer lv, EntityPlayer p) {
        if (p.isSpectator()) return;
        double amount = Contamination.underFoot(lv, p) * HAND_FROM_GROUND + Contamination.body(p) * HAND_FROM_BODY;
        if (amount < CLEAN) return;
        for (EnumHand hand : EnumHand.values()) {
            ItemStack s = p.getHeldItem(hand);
            if (!s.isEmpty()) add(s, (float) amount);
        }
    }

    public static float contaminateFromGround(WorldServer lv, net.minecraft.entity.item.EntityItem ie) {
        float ground = groundAt(lv, ie.getPosition());
        if (ground > 0) atLeast(ie.getItem(), (float) (ground * PICKUP_FROM_GROUND));
        return get(ie.getItem());
    }

    public static double dropContamination(WorldServer lv, net.minecraft.entity.EntityLivingBase e) {
        double dose = RadiationManager.doseOf(e);
        double svH = dose >= com.sqc.nuclearsq.radiation.RadiationValues.SV_SEVERE ? dose * DROP_PER_SV : 0;
        svH = Math.max(svH, Contamination.underFoot(lv, e) * PICKUP_FROM_GROUND);
        return svH < CLEAN ? 0 : Math.min(MAX, svH);
    }

    static float groundAt(WorldServer lv, BlockPos pos) {
        var z = Contamination.zones(lv);
        if (z.size() == 0) return 0f;
        return Math.max(z.get(pos), z.get(pos.down()));
    }

    public static double eatDose(ItemStack s) {
        if (s.isEmpty() || !(s.getItem() instanceof net.minecraft.item.ItemFood)) return 0;
        return get(s) * EAT_FACTOR;
    }
}
