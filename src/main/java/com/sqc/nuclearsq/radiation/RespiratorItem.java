package com.sqc.nuclearsq.radiation;
import com.sqc.nuclearsq.compat.block.TooltipContext;

import java.util.List;

import com.sqc.nuclearsq.registry.ModDataComponents;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.WorldServer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Slot;
import com.sqc.nuclearsq.compat.reg.ArmorItem;
import com.sqc.nuclearsq.compat.reg.SqArmorMaterial;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.ITooltipFlag;

public class RespiratorItem extends ArmorItem {
    public static final int FILTER_SECONDS = 600;
    public static final double DUST_BLOCK = 0.6;
    public static final double AIR_BLOCK = 0.95;
    public static final double SHIELD = 0.5;
    public static final double DIRTY_AIR_SV_H = 1e-4;
    public static final double DIRTY_FULL_SV_H = 0.05;
    public static final int MAX_WEAR_FACTOR = 5;
    public static final int LEAK_WEAR = 2;
    public static final int WARN_SECONDS = 60;

    public RespiratorItem(java.util.function.Supplier<SqArmorMaterial> material, com.sqc.nuclearsq.compat.reg.ItemProps props) {
        super(material, Type.HELMET, props);
    }

    public static int filterLeft(ItemStack mask) {
        return com.sqc.nuclearsq.compat.item.Components.getOrDefault(mask, ModDataComponents.FILTER_LEFT.get(), 0);
    }

    private static void setFilterLeft(ItemStack mask, int seconds) {
        com.sqc.nuclearsq.compat.item.Components.set(mask, ModDataComponents.FILTER_LEFT.get(), Math.max(0, Math.min(FILTER_SECONDS, seconds)));
    }

    public static ItemStack worn(EntityLivingBase e) {
        ItemStack head = e.getItemStackFromSlot(EntityEquipmentSlot.HEAD);
        return head.getItem() instanceof RespiratorItem ? head : ItemStack.EMPTY;
    }

    public static boolean active(EntityLivingBase e) {
        ItemStack m = worn(e);
        return !m.isEmpty() && filterLeft(m) > 0;
    }

    public static boolean comboActive(EntityLivingBase e) {
        ItemStack m = worn(e);
        return !m.isEmpty() && filterLeft(m) > 0 && com.sqc.nuclearsq.compat.item.Components.has(m, ModDataComponents.FILTER_COMBO.get());
    }

    public static double dustFactor(EntityLivingBase e) {
        return active(e) ? 1.0 - DUST_BLOCK : 1.0 /* LATER(stage3): exo ExoRadiation.dust */;
    }

    public static double airFactor(EntityLivingBase e) {
        return active(e) ? 1.0 - AIR_BLOCK : 1.0 /* LATER(stage3): exo ExoRadiation.air */;
    }

    public static void tick(WorldServer lv, EntityPlayer p, double outsideSvH) {
        ItemStack mask = worn(p);
        if (mask.isEmpty() || filterLeft(mask) <= 0) return;
        if (!Contamination.dirtyAir(lv, p) && outsideSvH < DIRTY_AIR_SV_H) return;
        double f = 1.0 + (MAX_WEAR_FACTOR - 1) * Math.min(1.0, outsideSvH / DIRTY_FULL_SV_H);
        wear(p, mask, (int) Math.round(f));
    }

    public static void leakWear(EntityPlayer p) {
        ItemStack mask = worn(p);
        if (!mask.isEmpty() && filterLeft(mask) > 0) wear(p, mask, LEAK_WEAR);
    }

    private static void wear(EntityPlayer p, ItemStack mask, int seconds) {
        int before = filterLeft(mask), after = Math.max(0, before - seconds);
        setFilterLeft(mask, after);
        if (!(p instanceof EntityPlayerMP sp) || sp instanceof net.minecraftforge.common.util.FakePlayer) return;
        if (after == 0) {
            sp.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.filter_empty"), true);
            sp.world.playSound(null, sp.getPosition(), net.minecraft.init.SoundEvents.ENTITY_ITEM_BREAK, SoundCategory.PLAYERS, 0.8f, 1.0f);
        } else if (before > WARN_SECONDS && after <= WARN_SECONDS) {
            sp.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.filter_low", after), true);
        }
    }

    public static boolean insert(EntityPlayer p, ItemStack mask, ItemStack filter) {
        if (filterLeft(mask) > 0) {
            message(p, "message.nuclearsq.filter_still_good");
            return false;
        }
        setFilterLeft(mask, FILTER_SECONDS);
        if (filter.getItem() instanceof RespiratorFilterItem f && f.combo()) com.sqc.nuclearsq.compat.item.Components.set(mask, ModDataComponents.FILTER_COMBO.get(), com.sqc.nuclearsq.compat.Unit.INSTANCE);
        else com.sqc.nuclearsq.compat.item.Components.remove(mask, ModDataComponents.FILTER_COMBO.get());
        if (!p.capabilities.isCreativeMode) filter.shrink(1);
        p.world.playSound(null, p.getPosition(), net.minecraft.init.SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.PLAYERS, 0.8f, 1.0f);
        message(p, "message.nuclearsq.filter_inserted");
        return true;
    }

    static void message(EntityPlayer p, String key) {
        if (p instanceof EntityPlayerMP sp && !(sp instanceof net.minecraftforge.common.util.FakePlayer)) {
            sp.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable(key), true);
        }
    }

    /** 1.21 click-filter-onto-mask in a slot; on 1.12 called from RespiratorFilterItem / inventory click hook */
    public boolean overrideOtherStackedOnMe(ItemStack stack, ItemStack other, Slot slot, Object action, EntityPlayer player, Object access) {
        if (!(other.getItem() instanceof RespiratorFilterItem) || !slot.canTakeStack(player)) return false;
        if (filterLeft(stack) > 0) return false;
        if (!player.world.isRemote) insert(player, stack, other);
        return true;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return filterLeft(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0f * filterLeft(stack) / FILTER_SECONDS);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return filterLeft(stack) <= WARN_SECONDS ? 0xE03C2C : 0x4AA3E0;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<ITextComponent> tip, ITooltipFlag flag) {
        int left = filterLeft(stack);
        if (left > 0) {
            tip.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable(com.sqc.nuclearsq.compat.item.Components.has(stack, ModDataComponents.FILTER_COMBO.get()) ? "tooltip.nuclearsq.respirator.filter_iodine" : "tooltip.nuclearsq.respirator.filter", time(left)).withStyle(left <= WARN_SECONDS ? TextFormatting.RED : TextFormatting.AQUA));
        } else {
            tip.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("tooltip.nuclearsq.respirator.empty").withStyle(TextFormatting.RED));
        }
        tip.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("tooltip.nuclearsq.respirator.hint").withStyle(TextFormatting.GRAY));
    }

    static String time(int seconds) {
        return (seconds / 60) + ":" + (seconds % 60 < 10 ? "0" : "") + (seconds % 60);
    }
}
