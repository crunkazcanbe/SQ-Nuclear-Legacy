package com.sqc.nuclearsq.kit;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.sqc.nuclearsq.NuclearSQ;
import com.sqc.nuclearsq.machine.big.BigMachine;

import net.minecraft.world.WorldServer;
import com.sqc.nuclearsq.compat.reg.IEventBus;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import com.sqc.nuclearsq.compat.reg.DeferredItem;
import com.sqc.nuclearsq.compat.reg.DeferredRegister;

public final class KitRegistry {
    private KitRegistry() {}

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(NuclearSQ.MODID);

    public static final List<String> IDS = ids();
    public static final Map<String, DeferredItem<MachineKitItem>> KITS = new LinkedHashMap<>();

    private static List<String> ids() {
        java.util.ArrayList<String> l = new java.util.ArrayList<>(List.of("turbine"));
        for (BigMachine m : BigMachine.values()) l.add(m.id);
        return List.copyOf(l);
    }

    static {
        for (String id : IDS) {
            KITS.put(id, ITEMS.registerItem(id + "_kit_sqc", p -> new MachineKitItem(id, p.stacksTo(1))));
        }
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        KitMarks.ATTACHMENTS.register(modBus);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(Events.class);
        // server stopped: KitMarks.clear() / LegacyResize.clear() run from NuclearCommands.serverStopped
    }

    public static final class Events {
        private Events() {}
        @net.minecraftforge.fml.common.eventhandler.SubscribeEvent
        public static void tick(net.minecraftforge.fml.common.gameevent.TickEvent.ServerTickEvent e) {
            if (e.phase != net.minecraftforge.fml.common.gameevent.TickEvent.Phase.END) return;
            KitMarks.tick();
            LegacyResize.tick();
        }
        @net.minecraftforge.fml.common.eventhandler.SubscribeEvent(priority = net.minecraftforge.fml.common.eventhandler.EventPriority.LOWEST)
        public static void breakBlock(net.minecraftforge.event.world.BlockEvent.BreakEvent e) { if (!e.isCanceled()) onBreak(e); }
    }

    private static void onBreak(net.minecraftforge.event.world.BlockEvent.BreakEvent e) {
        if (!(e.getWorld() instanceof WorldServer world) || !MachineKits.isPart(e.getState())) return;
        MachineKits.Placement pl = MachineKits.owner(world, e.getPos());
        if (pl == null) return;
        e.setCanceled(true);
        if (MachineKits.mayTake(world, pl, e.getPlayer())) MachineKits.dismantle(world, pl, true);
    }
}
