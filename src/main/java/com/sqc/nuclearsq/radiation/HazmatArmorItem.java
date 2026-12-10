package com.sqc.nuclearsq.radiation;
import com.sqc.nuclearsq.compat.block.TooltipContext;

import java.util.List;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.math.MathHelper;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.entity.EntityLivingBase;
import com.sqc.nuclearsq.compat.reg.ArmorItem;
import com.sqc.nuclearsq.compat.reg.SqArmorMaterial;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.ITooltipFlag;

public class HazmatArmorItem extends ArmorItem {
    public static final double[] SHIELD = {0.60, 0.85, 0.97};
    public static final double WEAR_FROM = 0.001, WEAR_FULL = 0.05;

    private final int tier;

    public HazmatArmorItem(java.util.function.Supplier<SqArmorMaterial> material, Type type, int tier, com.sqc.nuclearsq.compat.reg.ItemProps props) {
        super(material, type, props);
        this.tier = tier;
    }

    public int tier() {
        return tier;
    }

    public static double weight(Type type) {
        return switch (type) {
            case HELMET -> 0.25;
            case CHESTPLATE -> 0.35;
            case LEGGINGS -> 0.25;
            default -> 0.15;
        };
    }

    public static double shielding(EntityLivingBase e) {
        double s = 0;
        for (EntityEquipmentSlot slot : EntityEquipmentSlot.values()) {
            if (slot.getSlotType() != EntityEquipmentSlot.Type.ARMOR) continue;
            Item it = e.getItemStackFromSlot(slot).getItem();
            if (it instanceof HazmatArmorItem h) s += weight(h.getType()) * SHIELD[h.tier - 1];
            else if (it instanceof RespiratorItem) s += weight(Type.HELMET) * RespiratorItem.SHIELD;
            // LATER(stage3): exo helmet shielding (ExoRadiation.shield)
        }
        return MathHelper.clamp(s, 0, 0.99);
    }

    public static void wear(EntityLivingBase e, double rate) {
        if (rate < WEAR_FROM) return;
        double chance = Math.min(1.0, rate / WEAR_FULL);
        for (EntityEquipmentSlot slot : EntityEquipmentSlot.values()) {
            if (slot.getSlotType() != EntityEquipmentSlot.Type.ARMOR) continue;
            ItemStack st = e.getItemStackFromSlot(slot);
            if (st.getItem() instanceof HazmatArmorItem && e.getRNG().nextDouble() < chance) st.damageItem(1, e);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<ITextComponent> tip, ITooltipFlag flag) {
        tip.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("tooltip.nuclearsq.hazmat.tier", "I".repeat(tier))
                .withStyle(TextFormatting.YELLOW));
        tip.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("tooltip.nuclearsq.hazmat.piece",
                Math.round(weight(getType()) * SHIELD[tier - 1] * 100), Math.round(SHIELD[tier - 1] * 100)).withStyle(TextFormatting.GRAY));
    }
}
