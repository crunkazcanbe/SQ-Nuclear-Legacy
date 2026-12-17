package com.sqc.nuclearsq.client;

import com.sqc.nuclearsq.explosion.client.ExplosionFlash;
import com.sqc.nuclearsq.machine.client.DeviceScreen;
import com.sqc.nuclearsq.registry.MultiblockRegistry;
import com.sqc.nuclearsq.turbine.client.TurbineScreen;

import com.sqc.nuclearsq.NuclearSQ;

import com.sqc.nuclearsq.compat.gui.DeltaTracker;
import com.sqc.nuclearsq.client.compat.GuiGraphics;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.sqc.nuclearsq.compat.menu.RegisterMenuScreensEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;

@Mod.EventBusSubscriber(modid = NuclearSQ.MODID, value = Side.CLIENT)
public final class NuclearClient {
    private NuclearClient() {}

    /** called once from NuclearSQ client init (1.12 has no screen registration event) */
    public static void onRegisterScreens(RegisterMenuScreensEvent event) {
        event.register(MultiblockRegistry.TURBINE_MENU.get(), TurbineScreen::new);
        event.register(com.sqc.nuclearsq.registry.HeavyAssemblyRegistry.PIPE_FILTER_MENU.get(), com.sqc.nuclearsq.transport.client.PipeFilterScreen::new);
        event.register(MultiblockRegistry.DEVICE_MENU.get(), (com.sqc.nuclearsq.machine.DeviceMenu m, net.minecraft.entity.player.InventoryPlayer inv,
                net.minecraft.util.text.ITextComponent title) -> m.kind == com.sqc.nuclearsq.machine.DeviceMenu.ROD_DRIVE
                ? new com.sqc.nuclearsq.machine.client.RodDriveScreen(m, inv, title)
                : m.kind == com.sqc.nuclearsq.machine.DeviceMenu.AIRLOCK
                ? new com.sqc.nuclearsq.door.client.AirlockScreen(m, inv, title)
                : m.kind == com.sqc.nuclearsq.machine.DeviceMenu.DOOR
                ? new com.sqc.nuclearsq.door.client.DoorScreen(m, inv, title)
                : m.kind == com.sqc.nuclearsq.machine.DeviceMenu.POWER_GATE
                ? new com.sqc.nuclearsq.transport.client.PowerGateScreen(m, inv, title)
                : m.kind == com.sqc.nuclearsq.machine.DeviceMenu.BIG
                ? new com.sqc.nuclearsq.machine.client.BigMachineScreen(m, inv, title) : new DeviceScreen(m, inv, title));
        event.register(com.sqc.nuclearsq.registry.HeavyAssemblyRegistry.CRAFTER_MENU.get(), com.sqc.nuclearsq.machine.client.BigCrafterScreen::new);
        // LATER(stage3): nanobot canister screen
        event.register(com.sqc.nuclearsq.data.DataRegistry.TERMINAL_MENU.get(), com.sqc.nuclearsq.data.client.DataTerminalScreen::new);
        event.register(com.sqc.nuclearsq.data.DataRegistry.CONSOLE_MENU.get(), com.sqc.nuclearsq.data.client.DataConsoleScreen::new);
        event.register(com.sqc.nuclearsq.data.DataRegistry.LOGBOOK_MENU.get(), com.sqc.nuclearsq.data.client.LogbookScreen::new);
        event.register(com.sqc.nuclearsq.data.DataRegistry.POWER_MENU.get(), com.sqc.nuclearsq.data.client.PowerMonitorScreen::new);
        event.register(com.sqc.nuclearsq.data.DataRegistry.MULTI_MENU.get(), com.sqc.nuclearsq.data.client.DataMultiScreen::new);
        event.register(com.sqc.nuclearsq.storage.StorageRegistry.TERMINAL_MENU.get(), com.sqc.nuclearsq.storage.client.StorageTerminalScreen<com.sqc.nuclearsq.storage.StorageTerminalMenu>::new);
        event.register(com.sqc.nuclearsq.storage.StorageRegistry.CRAFTING_MENU.get(), com.sqc.nuclearsq.storage.client.CraftingTerminalScreen::new);
        event.register(com.sqc.nuclearsq.storage.StorageRegistry.RACK_MENU.get(), com.sqc.nuclearsq.storage.client.ServerRackScreen::new);
        event.register(com.sqc.nuclearsq.storage.StorageRegistry.ASSEMBLER_MENU.get(), com.sqc.nuclearsq.storage.client.ComponentAssemblerScreen::new);
        event.register(com.sqc.nuclearsq.storage.StorageRegistry.MONITOR_MENU.get(), com.sqc.nuclearsq.storage.client.StorageMonitorScreen::new);
        event.register(com.sqc.nuclearsq.storage.StorageRegistry.ITEM_PORT_MENU.get(), com.sqc.nuclearsq.storage.client.ItemPortScreen::new);
    }

    /** gui layer "explosion_flash", above everything */
    @SubscribeEvent
    public static void onOverlay(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) return;
        renderFlash(new GuiGraphics(null), new DeltaTracker(event.getPartialTicks()));
    }

    @SubscribeEvent
    public static void onLogout(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        net.minecraft.client.Minecraft.getMinecraft().addScheduledTask(NuclearClient::loggedOut);
    }

    private static void loggedOut() {
        com.sqc.nuclearsq.machine.big.BigMachineBlockEntity.clearDrives(true);
        com.sqc.nuclearsq.reactor.client.RodGlow.clearCache();
        OcclusionCull.clear();
        ExplosionFlash.ticksLeft = 0;
        com.sqc.nuclearsq.data.client.DataConsoleScreen.clearSession();
        if (!net.minecraft.client.Minecraft.getMinecraft().isIntegratedServerRunning()) com.sqc.nuclearsq.gamedata.GameData.resetToBuiltIn();
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (ExplosionFlash.ticksLeft > 0) ExplosionFlash.ticksLeft--;
    }

    private static void renderFlash(GuiGraphics g, DeltaTracker delta) {
        if (ExplosionFlash.ticksLeft <= 0) return;
        float t = ExplosionFlash.ticksLeft - delta.getGameTimeDeltaPartialTick(false);
        float alpha = ExplosionFlash.alpha(t);
        int a = (int) (alpha * 255f);
        if (a <= 0) return;
        g.fill(0, 0, g.guiWidth(), g.guiHeight(), (a << 24) | 0xFFFFFF);
    }
}
