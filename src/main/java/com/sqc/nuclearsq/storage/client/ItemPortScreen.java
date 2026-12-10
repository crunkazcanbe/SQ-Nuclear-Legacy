package com.sqc.nuclearsq.storage.client;

import com.sqc.nuclearsq.machine.client.TermKit;
import com.sqc.nuclearsq.storage.ItemPortBlockEntity;
import com.sqc.nuclearsq.storage.ItemPortMenu;

import com.sqc.nuclearsq.client.compat.GuiGraphics;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Slot;

public class ItemPortScreen extends com.sqc.nuclearsq.compat.gui.SqContainerScreen<ItemPortMenu> {
    private static final int ROW_Y = 22, BTN_H = 12;
    private static final int[][] BUTTONS = {{8, 76}, {88, 38}, {130, 38}};

    public ItemPortScreen(ItemPortMenu menu, InventoryPlayer inv, ITextComponent title) {
        super(menu, inv, title);
        imageWidth = ItemPortMenu.WIDTH;
        imageHeight = menu.height();
    }

    private static ITextComponent t(String key, Object... args) {
        return new com.sqc.nuclearsq.compat.gui.SqText.Translatable("gui.nuclearsq.item_port." + key, args);
    }

    private boolean over(int i, double mx, double my) {
        int x = leftPos + BUTTONS[i][0], y = topPos + ROW_Y;
        return mx >= x && mx < x + BUTTONS[i][1] && my >= y && my < y + BTN_H;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 && TermKit.styleClick(mx, my)) return true;
        for (int i = 0; i < BUTTONS.length; i++) {
            if (button == 0 && over(i, mx, my) && minecraft != null && minecraft.playerController != null) {
                minecraft.playerController.sendEnchantPacket(menu.containerId, i);
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    private ITextComponent state() {
        if (!menu.enabled()) return t("state.off");
        String p = menu.problem();
        if (p.isEmpty()) return new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.item_port.ok", menu.moved());
        return new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.item_port.problem." + p);
    }

    private int stateColor() {
        if (!menu.enabled()) return TermKit.MID;
        String p = menu.problem();
        return p.isEmpty() ? TermKit.GREEN : p.equals("idle") ? TermKit.MID : TermKit.AMBER;
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = leftPos, y = topPos, w = imageWidth, h = imageHeight;
        TermKit.monitor(g, x - 4, y - 4, w + 8, h + 8, 20);
        TermKit.header(g, font, title, new com.sqc.nuclearsq.compat.gui.SqText.Literal(""), x + 8, y + 7, w - 16, TermKit.MID);
        ITextComponent mode = t(menu.exporting() ? "mode.export" : "mode.import");
        ITextComponent[] labels = {mode, t(menu.enabled() ? "on" : "off"), t("clear")};
        ITextComponent[] tips = {t("mode.tip"), t("enable.tip"), t("clear.tip")};
        for (int i = 0; i < BUTTONS.length; i++) {
            boolean active = i == 0 ? menu.exporting() : i == 1 && menu.enabled();
            TermKit.button(g, font, x + BUTTONS[i][0], y + ROW_Y, BUTTONS[i][1], BTN_H, labels[i], TermKit.CYAN, true, over(i, mx, my), active);
            TermKit.tip(x + BUTTONS[i][0], y + ROW_Y, BUTTONS[i][1], BTN_H, labels[i], tips[i]);
        }
        ITextComponent filter = menu.hasFilter() ? t("filter") : t(menu.exporting() ? "filter.none_export" : "filter.none_import");
        TermKit.fit(g, font, filter, x + 8, y + ItemPortMenu.FILTER_Y - 11, w - 16, TermKit.MID);
        for (int i = 0; i < ItemPortBlockEntity.FILTER_SLOTS; i++) {
            Slot s = menu.inventorySlots.get(i);
            TermKit.frame(g, font, x + s.xPos - 1, y + s.yPos - 1, 18, 18, null, TermKit.CYAN);
            TermKit.tip(x + s.xPos - 1, y + s.yPos - 1, 18, 18, t("slot"), t("slot.tip"));
        }
        TermKit.fit(g, font, state(), x + 8, y + ItemPortMenu.FILTER_Y + 22, w - 16, stateColor());
        TermKit.rule(g, x + 8, y + ItemPortMenu.INV_Y - 6, w - 16, TermKit.FAINT);
        for (int i = ItemPortBlockEntity.FILTER_SLOTS; i < menu.inventorySlots.size(); i++) {
            Slot s = menu.inventorySlots.get(i);
            TermKit.frame(g, font, x + s.xPos - 1, y + s.yPos - 1, 18, 18, null, TermKit.FAINT);
        }
        TermKit.scanlines(g, x - 4, y - 4, w + 8, h + 8);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        if ((getSlotUnderMouse() != null && getSlotUnderMouse().getHasStack()) || !TermKit.renderTip(g, font, mx, my)) renderTooltip(g, mx, my);
    }
}
