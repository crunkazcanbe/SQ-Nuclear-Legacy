package com.sqc.nuclearsq.client;


import org.lwjgl.input.Keyboard;
import com.sqc.nuclearsq.NuclearSQ;

import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.Minecraft;
import net.minecraft.util.text.ITextComponent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import com.sqc.nuclearsq.compat.gui.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.EntityViewRenderEvent;

@Mod.EventBusSubscriber(modid = NuclearSQ.MODID, value = net.minecraftforge.fml.relauncher.Side.CLIENT)
public final class ZoomClient {
    private ZoomClient() {}

    public static final KeyBinding ZOOM_IN = new KeyBinding("key.nuclearsq.zoom_in",
            Keyboard.KEY_NONE, "key.categories.nuclearsq");
    public static final KeyBinding ZOOM_OUT = new KeyBinding("key.nuclearsq.zoom_out",
            Keyboard.KEY_NONE, "key.categories.nuclearsq");

    private static final double STEP = 1.5, MAX = 10.0;
    private static double target = 1.0, zoom = 1.0, oZoom = 1.0;

    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(ZOOM_IN);
        event.register(ZOOM_OUT);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        double before = target;
        while (ZOOM_IN.isPressed()) target = Math.min(MAX, target * STEP);
        while (ZOOM_OUT.isPressed()) target = Math.max(1.0, target / STEP);
        if (target < 1.01) target = 1.0;
        if (mc.player == null) { target = zoom = oZoom = 1.0; return; }
        if (target != before)
            mc.player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.zoom", String.format("%.1f", target)), true);
        oZoom = zoom;
        zoom += (target - zoom) * 0.4;
        if (Math.abs(target - zoom) < 0.005) zoom = target;
    }

    @SubscribeEvent
    public static void onFov(EntityViewRenderEvent.FOVModifier event) {
        double z = oZoom + (zoom - oZoom) * event.getRenderPartialTicks();
        if (z > 1.0001) event.setFOV((float) (event.getFOV() / z));
    }
}
