package com.sqc.nuclearsq.client;
import com.sqc.nuclearsq.compat.reg.BuiltInRegistries;

import java.util.Map;

import com.sqc.nuclearsq.NuclearSQ;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.util.text.ITextComponent;
import com.sqc.nuclearsq.client.compat.GuiGraphics;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;

@Mod.EventBusSubscriber(modid = NuclearSQ.MODID, value = Side.CLIENT)
public final class CreativeTabBanners {
    private CreativeTabBanners() {}

    private static final Map<String, Integer> COLORS = Map.ofEntries(
            Map.entry("manufacturing", 0xE68228), Map.entry("chemistry", 0x64C864),
            Map.entry("robotics", 0x9B6EDC), Map.entry("computing", 0x34CFB4),
            Map.entry("energy", 0x2F97C8), Map.entry("reactor", 0x3C6EE6),
            Map.entry("protection", 0xE6C828), Map.entry("weapons", 0xD23C3C));

    private static String group(ItemStack st) {
        return st.hasTagCompound() ? st.getTagCompound().getString("g") : "";
    }

    private static String idOf(ItemStack st) {
        var key = BuiltInRegistries.ITEM.getKey(st.getItem());
        return key != null && key.getNamespace().equals(NuclearSQ.MODID) ? key.getPath() : "";
    }

    @SubscribeEvent
    public static void onTooltipHide(RenderTooltipEvent.Pre e) {
        if (idOf(e.getStack()).equals("spacer_sqc") && group(e.getStack()).isEmpty()) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent e) {
        String id = idOf(e.getItemStack());
        String g = id.startsWith("header_") ? id.substring(7, id.length() - 4)
                : id.equals("spacer_sqc") ? group(e.getItemStack()) : "";
        if (g.isEmpty()) return;
        var tip = e.getToolTip();
        tip.clear();
        tip.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("item.nuclearsq.header_" + g + "_sqc.name").withStyle(TextFormatting.GOLD, TextFormatting.BOLD).getFormattedText());
        for (String line : new com.sqc.nuclearsq.compat.gui.SqText.Translatable("tooltip.nuclearsq.group." + g).getUnformattedText().split("\\n"))
            tip.add(TextFormatting.GRAY + line);
    }

    @SubscribeEvent
    public static void onRender(GuiScreenEvent.DrawScreenEvent.Post e) {
        if (!(e.getGui() instanceof GuiContainerCreative s)) return;
        if (s.getSelectedTabIndex() != NuclearSQ.TAB.getIndex()) return;
        GuiGraphics g = new GuiGraphics(s);
        var font = Minecraft.getMinecraft().fontRenderer;
        for (int i = 0; i < 45 && i < s.inventorySlots.inventorySlots.size(); i++) {
            Slot slot = s.inventorySlots.inventorySlots.get(i);
            ItemStack st = slot.getStack();
            if (st.isEmpty()) continue;
            var key = BuiltInRegistries.ITEM.getKey(st.getItem());
            if (!key.getNamespace().equals(NuclearSQ.MODID) || !key.getPath().startsWith("header_")) continue;
            if (i % 9 != 0) continue;
            String id = key.getPath().substring("header_".length(), key.getPath().length() - "_sqc".length());
            int rgb = COLORS.getOrDefault(id, 0x888888);
            int x = s.getGuiLeft() + slot.xPos - 1, y = s.getGuiTop() + slot.yPos - 1, w = 9 * 18, h = 18;
            g.pose().pushPose();
            g.pose().translate(0, 0, 300);
            g.fill(x, y, x + w, y + h, 0xFF000000);
            g.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF000000 | brighten(rgb, 1.0f), 0xFF000000 | brighten(rgb, 0.55f));
            g.drawString(font, st.getDisplayName().replace("§6", ""), x + 6, y + 5, 0xFFFFFF, true);
            g.pose().popPose();
        }
    }

    private static int brighten(int rgb, float f) {
        int r = (int) (((rgb >> 16) & 255) * f), gr = (int) (((rgb >> 8) & 255) * f), b = (int) ((rgb & 255) * f);
        return (r << 16) | (gr << 8) | b;
    }
}
