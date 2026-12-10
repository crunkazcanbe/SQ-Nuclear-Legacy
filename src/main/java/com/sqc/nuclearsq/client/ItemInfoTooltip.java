package com.sqc.nuclearsq.client;
import com.sqc.nuclearsq.compat.reg.BuiltInRegistries;

import java.util.ArrayList;
import java.util.List;

import com.sqc.nuclearsq.NuclearSQ;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;

@Mod.EventBusSubscriber(modid = NuclearSQ.MODID, value = net.minecraftforge.fml.relauncher.Side.CLIENT)
public final class ItemInfoTooltip {
    private ItemInfoTooltip() {}

    private static final int WIDTH = 220;

    public static String infoKey(ItemStack st) {
        return (st.getTranslationKey().startsWith("tile.") ? "block." + st.getTranslationKey().substring(5) : st.getTranslationKey()) + ".info";
    }

    public static boolean wantsInfo(String path) {
        return !path.startsWith("header_") && !path.equals("spacer_sqc");
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onTooltip(ItemTooltipEvent e) {
        if (e.getEntityPlayer() == null) return;
        ItemStack st = e.getItemStack();
        var id = BuiltInRegistries.ITEM.getKey(st.getItem());
        if (!id.getNamespace().equals(NuclearSQ.MODID) || !wantsInfo(id.getPath())) return;
        String key = infoKey(st);
        if (!I18n.hasKey(key)) return;

        List<ITextComponent> add = new ArrayList<>();
        if (GuiScreen.isShiftKeyDown()) {
            var font = Minecraft.getMinecraft().fontRenderer;
            for (String para : I18n.format(key).split("\n")) {
                for (String line : font.listFormattedStringToWidth(para, WIDTH)) {
                    add.add(new com.sqc.nuclearsq.compat.gui.SqText.Literal(line).withStyle(TextFormatting.GRAY));
                }
            }
        } else {
            add.add(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("tooltip.nuclearsq.info.hint").withStyle(TextFormatting.DARK_GRAY));
        }

        List<String> tip = e.getToolTip();
        int at = tip.size();
        if (e.getFlags().isAdvanced()) {
            String idText = id.toString();
            for (int i = 1; i < tip.size(); i++) {
                if (TextFormatting.getTextWithoutFormattingCodes(tip.get(i)).equals(idText)) {
                    at = i;
                    break;
                }
            }
        }
        for (int i = add.size() - 1; i >= 0; i--) tip.add(at, add.get(i).getFormattedText());
    }
}
