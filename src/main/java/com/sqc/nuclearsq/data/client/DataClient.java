package com.sqc.nuclearsq.data.client;

import com.sqc.nuclearsq.NuclearSQ;
import com.sqc.nuclearsq.data.DataRegistry;

import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.sqc.nuclearsq.compat.render.EntityRenderersEvent;

public final class DataClient {
    private DataClient() {}

    /** called by the client proxy (EntityRenderersEvent is a compat object, not a Forge event) */
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(DataRegistry.INSTRUMENT_BE.get(), InstrumentRenderer::new);
        event.registerBlockEntityRenderer(DataRegistry.MULTI_BE.get(), DataMultiRenderer::new);
        event.registerBlockEntityRenderer(DataRegistry.LOGBOOK_BE.get(), LogbookRenderer::new);
        event.registerBlockEntityRenderer(DataRegistry.POWER_BE.get(), PowerMonitorRenderer::new);
        event.registerBlockEntityRenderer(DataRegistry.WALL_BE.get(), ControlWallRenderer::new);
        event.registerBlockEntityRenderer(com.sqc.nuclearsq.storage.StorageRegistry.MONITOR_BE.get(), com.sqc.nuclearsq.storage.client.StorageMonitorRenderer::new);
    }
}
