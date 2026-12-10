package com.sqc.nuclearsq.radiation;

import com.sqc.nuclearsq.NuclearSQ;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.WorldServer;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = NuclearSQ.MODID)
public final class ItemContaminationEvents {
    private ItemContaminationEvents() {}

    private static final float TOOLTIP_RED = 0.001f;

    @SubscribeEvent
    public static void onPickup(net.minecraftforge.event.entity.player.EntityItemPickupEvent event) {
        EntityItem ie = event.getItem();
        if (!(ie.world instanceof WorldServer lv)) return;
        ItemContamination.contaminateFromGround(lv, ie);
    }

    @SubscribeEvent
    public static void onLivingDrops(net.minecraftforge.event.entity.living.LivingDropsEvent event) {
        EntityLivingBase e = event.getEntityLiving();
        if (!(e.world instanceof WorldServer lv) || event.getDrops().isEmpty()) return;
        double svH = ItemContamination.dropContamination(lv, e);
        if (svH <= 0) return;
        for (EntityItem ie : event.getDrops()) ItemContamination.atLeast(ie.getItem(), (float) svH);
    }

    @SubscribeEvent
    public static void onBlockDrops(net.minecraftforge.event.world.BlockEvent.HarvestDropsEvent event) {
        if (event.getDrops().isEmpty() || !(event.getWorld() instanceof WorldServer lv)) return;
        float ground = ItemContamination.groundAt(lv, event.getPos());
        if (ground <= 0) return;
        float svH = (float) (ground * ItemContamination.PICKUP_FROM_GROUND);
        for (ItemStack st : event.getDrops()) ItemContamination.atLeast(st, svH);
    }

    @SubscribeEvent
    public static void onFinishUsing(net.minecraftforge.event.entity.living.LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof EntityPlayer p) || p.world.isRemote) return;
        double add = ItemContamination.eatDose(event.getItem());
        if (add <= 0) return;
        Contamination.setBody(p, Contamination.body(p) + add);
        p.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.ate_contaminated").withStyle(TextFormatting.RED), false);
    }

    @SubscribeEvent
    public static void onTooltip(net.minecraftforge.event.entity.player.ItemTooltipEvent event) {
        ItemStack s = event.getItemStack();
        float c = ItemContamination.get(s);
        if (c <= 0) return;
        event.getToolTip().add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("tooltip.nuclearsq.contaminated", RadiationManager.fmtRate(c))
                .withStyle(c >= TOOLTIP_RED ? TextFormatting.RED : TextFormatting.YELLOW).getFormattedText());
    }
}
