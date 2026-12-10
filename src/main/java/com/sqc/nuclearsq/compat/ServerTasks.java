package com.sqc.nuclearsq.compat;

import com.sqc.nuclearsq.NuclearSQ;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.List;

/** 1.21 server.tell(new TickTask(tick, r)): run at the start of a later server tick (1.12 addScheduledTask runs inline on the server thread) */
@Mod.EventBusSubscriber(modid = NuclearSQ.MODID)
public final class ServerTasks {
    private ServerTasks() {}
    private static final List<Runnable> NEXT = new ArrayList<>();
    public static synchronized void nextTick(Runnable r) { NEXT.add(r); }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.START) return;
        List<Runnable> run;
        synchronized (ServerTasks.class) { if (NEXT.isEmpty()) return; run = new ArrayList<>(NEXT); NEXT.clear(); }
        for (Runnable r : run) r.run();
    }
}
