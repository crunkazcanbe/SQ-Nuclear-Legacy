package com.sqc.nuclearsq.radiation.client;

import com.sqc.nuclearsq.NuclearSQ;
import com.sqc.nuclearsq.network.GeigerPayload;
import com.sqc.nuclearsq.radiation.GeigerCounterItem;
import com.sqc.nuclearsq.radiation.RadiationManager;

import com.sqc.nuclearsq.compat.gui.DeltaTracker;
import net.minecraft.client.Minecraft;
import com.sqc.nuclearsq.client.compat.GuiGraphics;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.sqc.nuclearsq.compat.gui.RegisterGuiLayersEvent;
import com.sqc.nuclearsq.compat.gui.VanillaGuiLayers;

@Mod.EventBusSubscriber(modid = NuclearSQ.MODID, value = net.minecraftforge.fml.relauncher.Side.CLIENT)
public final class GeigerHud {
    private GeigerHud() {}

    private static final String ID = "geiger";
    private static final long STALE_MS = 2000L;

    private static volatile float rate;
    private static volatile long lastMs;

    public static void receive(GeigerPayload p) {
        rate = p.rate();
        lastMs = System.currentTimeMillis();
        GeigerCompass.receive(p);
    }

    @SubscribeEvent
    public static void onRegisterLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.AIR_LEVEL, new ResourceLocation(NuclearSQ.MODID, "geiger"), GeigerHud::render);
    }

    private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};

    private static String compassText(net.minecraft.entity.player.EntityPlayer p) {
        if (GeigerCompass.here()) return new com.sqc.nuclearsq.compat.gui.SqText.Translatable("hud.nuclearsq.geiger.here").getFormattedText();
        int dir = Math.floorMod(Math.round(GeigerCompass.rawTurns(p) * 8f), 8);
        double dy = GeigerCompass.heightDiff(p);
        String vert = dy > 3 ? " ▲" : dy < -3 ? " ▼" : "";
        return ARROWS[dir] + " " + Math.round(GeigerCompass.distance(p)) + " m" + vert;
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.gameSettings.hideGUI || mc.playerController == null) return;
        if (GeigerCounterItem.activeCounter(mc.player) == null || System.currentTimeMillis() - lastMs > STALE_MS) return;
        float r = rate;
        int col = switch (GeigerCounterItem.level(r)) {
            case 2 -> (System.currentTimeMillis() / 400L) % 2 == 0 ? 0xFFFF4040 : 0xFFFF9090;
            case 1 -> 0xFFFFB020;
            default -> 0xFFC4CCD6;
        };
        var font = mc.fontRenderer;
        String reading = "☢ " + RadiationManager.fmtRate(r);
        String compass = GeigerCompass.active() ? "  " + compassText(mc.player) : "";
        int bw = com.sqc.nuclearsq.compat.gui.Fonts.width(font, reading) + com.sqc.nuclearsq.compat.gui.Fonts.width(font, compass) + 6, bh = 11;
        int sw = g.guiWidth(), sh = g.guiHeight();
        boolean bars = mc.playerController.gameIsSurvivalOrAdventure();
        int top = Math.max(net.minecraftforge.client.GuiIngameForge.left_height, net.minecraftforge.client.GuiIngameForge.right_height);
        int defY = bars ? sh - top - bh : sh - 34;
        int[] p = HudLayout.place(ID, bw, bh, (sw - bw) / 2, defY, sw, sh);
        if (bars && !HudLayout.isMoved(ID)) {
            net.minecraftforge.client.GuiIngameForge.left_height = top + bh;
            net.minecraftforge.client.GuiIngameForge.right_height = top + bh;
        }
        g.fill(p[0], p[1], p[0] + bw, p[1] + bh, 0x900B0D12);
        g.drawString(font, reading, p[0] + 3, p[1] + 2, col, false);
        if (!compass.isEmpty()) g.drawString(font, compass, p[0] + 3 + com.sqc.nuclearsq.compat.gui.Fonts.width(font, reading), p[1] + 2, GeigerCompass.color(), false);
        HudLayout.outline(g, ID);
    }
}
