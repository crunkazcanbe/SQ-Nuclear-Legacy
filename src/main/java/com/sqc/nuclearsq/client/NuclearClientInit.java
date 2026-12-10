package com.sqc.nuclearsq.client;

import com.sqc.nuclearsq.compat.reg.IEventBus;
import com.sqc.nuclearsq.compat.render.EntityRenderersEvent;

/** client-only setup the original did through mod-bus client events; only loaded when NuclearSQ runs on a client */
public final class NuclearClientInit {
    private NuclearClientInit() {}

    /** preInit: key mappings (listeners added by MultiblockRegistry on the client), client command */
    public static void preInit() {
        IEventBus.MOD.post(new com.sqc.nuclearsq.compat.gui.RegisterKeyMappingsEvent());
        PerfProbe.registerClientCommand();
    }

    /** init: block entity renderers and menu screens (registries are filled by now) */
    public static void init() {
        EntityRenderersEvent.RegisterRenderers r = new EntityRenderersEvent.RegisterRenderers();
        com.sqc.nuclearsq.machine.big.client.BigMachineClient.registerRenderers();
        com.sqc.nuclearsq.transport.client.GridClient.onRegisterRenderers(r);
        com.sqc.nuclearsq.data.client.DataClient.onRegisterRenderers(r);
        com.sqc.nuclearsq.turbine.client.TurbineClient.onRegisterRenderers(r);
        com.sqc.nuclearsq.reactor.client.ReactorClient.onRegisterRenderers(r);
        com.sqc.nuclearsq.door.client.DoorRenderer.onRegisterRenderers(r);
        NuclearClient.onRegisterScreens(new com.sqc.nuclearsq.compat.menu.RegisterMenuScreensEvent());
    }
}
