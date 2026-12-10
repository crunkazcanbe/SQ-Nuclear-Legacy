package com.sqc.nuclearsq.compat.gui;

import com.sqc.nuclearsq.client.compat.GuiGraphics;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent.ElementType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * NeoForge RegisterGuiLayersEvent on 1.12: posted once on the Forge bus (first HUD frame); each layer is drawn in
 * RenderGameOverlayEvent.Post (registerAbove) / .Pre (registerBelow) of the matching vanilla element (VanillaGuiLayers).
 */
public final class RegisterGuiLayersEvent extends Event {
    @FunctionalInterface public interface Layer { void render(GuiGraphics g, DeltaTracker delta); }

    private static final Map<ElementType, List<Layer>> ABOVE = new EnumMap<>(ElementType.class), BELOW = new EnumMap<>(ElementType.class);
    private static boolean posted;

    public void registerAbove(ElementType anchor, ResourceLocation id, Layer l) { ABOVE.computeIfAbsent(anchor, k -> new ArrayList<>()).add(l); }
    public void registerBelow(ElementType anchor, ResourceLocation id, Layer l) { BELOW.computeIfAbsent(anchor, k -> new ArrayList<>()).add(l); }
    public void registerAboveAll(ResourceLocation id, Layer l) { registerAbove(ElementType.ALL, id, l); }
    public void registerBelowAll(ResourceLocation id, Layer l) { registerBelow(ElementType.ALL, id, l); }

    @net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = com.sqc.nuclearsq.NuclearSQ.MODID, value = net.minecraftforge.fml.relauncher.Side.CLIENT)
    public static final class Hooks {
        private Hooks() {}
        private static void post() { if (!posted) { posted = true; MinecraftForge.EVENT_BUS.post(new RegisterGuiLayersEvent()); } }
        @SubscribeEvent
        public static void pre(RenderGameOverlayEvent.Pre e) { post(); draw(BELOW.get(e.getType()), e.getPartialTicks()); }
        @SubscribeEvent
        public static void post(RenderGameOverlayEvent.Post e) { post(); draw(ABOVE.get(e.getType()), e.getPartialTicks()); }
        private static void draw(List<Layer> ls, float pt) {
            if (ls == null || ls.isEmpty()) return;
            GuiGraphics g = new GuiGraphics(Minecraft.getMinecraft().currentScreen);
            DeltaTracker d = new DeltaTracker(pt);
            for (Layer l : ls) l.render(g, d);
        }
    }
}
