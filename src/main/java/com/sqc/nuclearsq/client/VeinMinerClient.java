package com.sqc.nuclearsq.client;

import com.sqc.nuclearsq.compat.gui.GLFW;

import org.lwjgl.input.Keyboard;
import com.sqc.nuclearsq.NuclearSQ;
import com.sqc.nuclearsq.network.VeinMinePayload;

import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import com.sqc.nuclearsq.compat.gui.RegisterKeyMappingsEvent;
import com.sqc.nuclearsq.compat.net.PacketDistributor;

@Mod.EventBusSubscriber(modid = NuclearSQ.MODID, value = net.minecraftforge.fml.relauncher.Side.CLIENT)
public final class VeinMinerClient {
    private VeinMinerClient() {}

    public static final KeyBinding VEIN_MINE = new KeyBinding("key.nuclearsq.vein_mine",
            Keyboard.KEY_GRAVE, "key.categories.nuclearsq");

    private static boolean sent;

    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(VEIN_MINE);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.getConnection() == null) {
            sent = false;
            return;
        }
        boolean held = VEIN_MINE.isKeyDown();
        if (held != sent) {
            sent = held;
            PacketDistributor.sendToServer(new VeinMinePayload(held));
        }
    }
}
